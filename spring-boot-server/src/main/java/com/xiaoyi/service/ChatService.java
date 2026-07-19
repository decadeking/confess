package com.xiaoyi.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaoyi.dto.ChatResponse;
import com.xiaoyi.dto.ChatRequest;
import com.xiaoyi.entity.ChatMessage;
import com.xiaoyi.entity.Document;
import com.xiaoyi.repository.ChatMessageRepository;
import com.xiaoyi.repository.DocumentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChatService {

    private final DocumentRepository documentRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${xiaoyi.offline.max-results:10}")
    private int maxResults;

    @Value("${fastapi.base-url:http://localhost:8000}")
    private String fastApiBaseUrl;

    @Value("${fastapi.timeout:60000}")
    private int fastApiTimeout;

    /** 离线模式：MySQL FULLTEXT + LIKE 关键字查询 */
    public ChatResponse handleOffline(Long userId, String sessionId, String content) {
        // 保存用户消息
        saveMessage(userId, sessionId, "user", content, null);

        // 关键字检索
        List<Document> docs = documentRepository.searchByKeyword(userId, content, maxResults);

        String aiContent;
        List<ChatResponse.SourceRef> sources;

        if (docs.isEmpty()) {
            aiContent = "[离线模式] 未找到匹配的学习资料。请尝试其他关键词，或联网后使用语义检索。";
            sources = Collections.emptyList();
        } else {
            StringBuilder sb = new StringBuilder();
            sb.append("[离线关键字匹配] 找到 ").append(docs.size()).append(" 条相关内容：\n\n");
            for (int i = 0; i < docs.size(); i++) {
                Document doc = docs.get(i);
                sb.append("--- ").append(doc.getTitle()).append(" ---\n");
                sb.append(truncate(doc.getContent(), 500));
                if (i < docs.size() - 1) sb.append("\n\n");
            }
            aiContent = sb.toString();
            sources = docs.stream().map(d -> ChatResponse.SourceRef.builder()
                    .docId(String.valueOf(d.getId()))
                    .title(d.getTitle())
                    .snippet(truncate(d.getContent(), 200))
                    .build()).collect(Collectors.toList());
        }

        // 保存 AI 回复
        ChatMessage saved = saveMessage(userId, sessionId, "assistant", aiContent, null);

        return ChatResponse.builder()
                .id(String.valueOf(saved.getId()))
                .role("assistant")
                .content(aiContent)
                .timestamp(saved.getTimestamp())
                .mode("offline")
                .sources(sources)
                .build();
    }

    /** 在线模式：代理到 FastAPI RAG + LLM */
    public ChatResponse handleOnline(Long userId, String sessionId, String content,
                                      List<ChatRequest.HistoryItem> history) {
        // 保存用户消息
        saveMessage(userId, sessionId, "user", content, null);

        try {
            // 构造请求到 FastAPI
            var body = objectMapper.createObjectNode();
            body.put("user_id", userId);
            body.put("session_id", sessionId);
            body.put("content", content);
            var historyArr = body.putArray("history");
            if (history != null) {
                for (var h : history) {
                    var item = objectMapper.createObjectNode();
                    item.put("role", h.getRole());
                    item.put("content", h.getContent());
                    historyArr.add(item);
                }
            }

            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(10))
                    .build();

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(fastApiBaseUrl + "/api/chat"))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofMillis(fastApiTimeout))
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                JsonNode node = objectMapper.readTree(response.body());
                JsonNode data = node.get("data");
                String aiContent = data.get("content").asText();
                String msgId = data.has("id") ? data.get("id").asText() : UUID.randomUUID().toString();

                ChatMessage saved = saveMessage(userId, sessionId, "assistant", aiContent, null);

                return ChatResponse.builder()
                        .id(String.valueOf(saved.getId()))
                        .role("assistant")
                        .content(aiContent)
                        .timestamp(saved.getTimestamp())
                        .mode("online")
                        .sources(Collections.emptyList())
                        .build();
            }

            log.warn("FastAPI returned status: {}", response.statusCode());
        } catch (Exception e) {
            log.error("Online chat error", e);
        }

        // 在线模式降级
        String fallback = "[在线模式] RAG 服务暂时不可用，已切换至离线关键字匹配。";
        ChatMessage saved = saveMessage(userId, sessionId, "assistant", fallback, null);

        return ChatResponse.builder()
                .id(String.valueOf(saved.getId()))
                .role("assistant")
                .content(fallback)
                .timestamp(saved.getTimestamp())
                .mode("offline")
                .build();
    }

    /** 获取对话历史 */
    public List<ChatMessage> getHistory(Long userId, String sessionId) {
        return chatMessageRepository.findByUserIdAndSessionIdOrderByTimestampAsc(userId, sessionId);
    }

    private ChatMessage saveMessage(Long userId, String sessionId, String role,
                                     String content, Long docId) {
        ChatMessage msg = ChatMessage.builder()
                .userId(userId)
                .sessionId(sessionId)
                .role(role.equals("user") ? ChatMessage.MessageRole.user : ChatMessage.MessageRole.assistant)
                .content(content)
                .timestamp(System.currentTimeMillis())
                .matchedDocId(docId)
                .build();
        return chatMessageRepository.save(msg);
    }

    private String truncate(String text, int maxLen) {
        if (text == null) return "";
        return text.length() <= maxLen ? text : text.substring(0, maxLen) + "...";
    }
}
