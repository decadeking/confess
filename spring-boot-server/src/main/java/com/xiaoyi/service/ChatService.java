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
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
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

    @Value("${fastapi.timeout:120000}")
    private int fastApiTimeout;

    /** 离线模式：MySQL FULLTEXT + LIKE 关键字查询 */
    public ChatResponse handleOffline(Long userId, String sessionId, String content) {
        // 保存用户消息
        saveMessage(userId, sessionId, "user", content, "offline", false, null, null);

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

        // 持久化 sources JSON（便于后续溯源）
        String sourcesJson = serializeSources(sources);
        ChatMessage saved = saveMessage(userId, sessionId, "assistant", aiContent,
                "offline", false, sourcesJson, null);

        return ChatResponse.builder()
                .id(String.valueOf(saved.getId()))
                .role("assistant")
                .content(aiContent)
                .timestamp(saved.getTimestamp())
                .mode("offline")
                .isRag(false)
                .sources(sources)
                .build();
    }

    /** 在线模式：代理到 FastAPI RAG + LLM */
    public ChatResponse handleOnline(Long userId, String sessionId, String content,
                                      List<ChatRequest.HistoryItem> history) {
        saveMessage(userId, sessionId, "user", content, "online", false, null, null);

        try {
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

            String bodyJson = objectMapper.writeValueAsString(body);
            log.info("[Chat] POST {} body={}", fastApiBaseUrl + "/api/chat", bodyJson);

            HttpClient client = HttpClient.newBuilder()
                    .version(HttpClient.Version.HTTP_1_1)
                    .connectTimeout(Duration.ofSeconds(10))
                    .build();

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(fastApiBaseUrl + "/api/chat"))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofMillis(fastApiTimeout))
                    .POST(HttpRequest.BodyPublishers.ofString(bodyJson, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                JsonNode node = objectMapper.readTree(response.body());
                JsonNode data = node.get("data");
                // FastAPI 实际返回：data.message.{content, sources, is_rag}
                JsonNode messageNode = data != null ? data.get("message") : null;
                if (messageNode != null) {
                    String aiContent = messageNode.path("content").asText("");
                    String msgId = messageNode.path("id").asText(UUID.randomUUID().toString());
                    boolean isRag = messageNode.path("is_rag").asBoolean(false);

                    List<ChatResponse.SourceRef> sources = new ArrayList<>();
                    JsonNode sourcesNode = messageNode.path("sources");
                    if (sourcesNode.isArray()) {
                        for (JsonNode s : sourcesNode) {
                            sources.add(ChatResponse.SourceRef.builder()
                                    .docId(s.path("doc_id").asText(""))
                                    .title(s.path("title").asText(""))
                                    .snippet(s.path("snippet").asText(""))
                                    .score(s.has("score") ? s.path("score").asDouble() : null)
                                    .build());
                        }
                    }

                    String sourcesJson = serializeSources(sources);
                    ChatMessage saved = saveMessage(userId, sessionId, "assistant", aiContent,
                            "online", isRag, sourcesJson, null);

                    return ChatResponse.builder()
                            .id(String.valueOf(saved.getId()))
                            .role("assistant")
                            .content(aiContent)
                            .timestamp(saved.getTimestamp())
                            .mode("online")
                            .isRag(isRag)
                            .sources(sources)
                            .build();
                }
            }

            log.warn("FastAPI returned status: {} body={}", response.statusCode(), response.body());
        } catch (Exception e) {
            log.error("Online chat error", e);
        }

        // 在线模式降级
        String fallback = "[在线模式] RAG 服务暂时不可用，已切换至离线关键字匹配。";
        ChatMessage saved = saveMessage(userId, sessionId, "assistant", fallback,
                "offline", false, null, null);

        return ChatResponse.builder()
                .id(String.valueOf(saved.getId()))
                .role("assistant")
                .content(fallback)
                .timestamp(saved.getTimestamp())
                .mode("offline")
                .isRag(false)
                .build();
    }

    /** 在线模式 SSE 流式：代理 FastAPI 的 /api/chat/stream */
    public SseEmitter handleOnlineStream(Long userId, String sessionId, String content,
                                          List<ChatRequest.HistoryItem> history) {
        SseEmitter emitter = new SseEmitter((long) fastApiTimeout + 5000L);

        // 保存用户消息
        saveMessage(userId, sessionId, "user", content, "online", false, null, null);

        Thread.startVirtualThread(() -> {
            StringBuilder fullAnswer = new StringBuilder();
            // 捕获 meta 事件里的 sources 与 is_rag，流结束后随 AI 消息一起落库
            List<ChatResponse.SourceRef> capturedSources = new ArrayList<>();
            boolean[] capturedIsRag = {false};
            try {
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

                String bodyJson = objectMapper.writeValueAsString(body);
                log.info("[ChatStream] POST {} body={}", fastApiBaseUrl + "/api/chat/stream", bodyJson);

                HttpClient client = HttpClient.newBuilder()
                        .version(HttpClient.Version.HTTP_1_1)
                        .connectTimeout(Duration.ofSeconds(10))
                        .build();

                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(fastApiBaseUrl + "/api/chat/stream"))
                        .header("Content-Type", "application/json")
                        .header("Accept", "text/event-stream")
                        .timeout(Duration.ofMillis(fastApiTimeout))
                        .POST(HttpRequest.BodyPublishers.ofString(bodyJson, StandardCharsets.UTF_8))
                        .build();

                HttpResponse<java.io.InputStream> response = client.send(
                        request, HttpResponse.BodyHandlers.ofInputStream());

                if (response.statusCode() != 200) {
                    emitter.send(SseEmitter.event()
                            .name("error")
                            .data("{\"message\":\"FastAPI status " + response.statusCode() + "\"}"));
                    emitter.complete();
                    return;
                }

                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(response.body(), StandardCharsets.UTF_8))) {
                    String line;
                    String currentEvent = "message";
                    StringBuilder dataBuf = new StringBuilder();
                    while ((line = reader.readLine()) != null) {
                        if (line.isEmpty()) {
                            // event 结束
                            if (dataBuf.length() > 0) {
                                String data = dataBuf.toString();
                                emitter.send(SseEmitter.event().name(currentEvent).data(data));
                                if ("meta".equals(currentEvent)) {
                                    try {
                                        JsonNode metaNode = objectMapper.readTree(data);
                                        capturedIsRag[0] = metaNode.path("is_rag").asBoolean(false);
                                        JsonNode srcs = metaNode.path("sources");
                                        if (srcs.isArray()) {
                                            for (JsonNode s : srcs) {
                                                capturedSources.add(ChatResponse.SourceRef.builder()
                                                        .docId(s.path("doc_id").asText(""))
                                                        .title(s.path("title").asText(""))
                                                        .snippet(s.path("snippet").asText(""))
                                                        .score(s.has("score") ? s.path("score").asDouble() : null)
                                                        .build());
                                            }
                                        }
                                    } catch (Exception ignored) {}
                                } else if ("delta".equals(currentEvent)) {
                                    JsonNode deltaNode = objectMapper.readTree(data);
                                    String piece = deltaNode.path("content").asText("");
                                    fullAnswer.append(piece);
                                }
                                dataBuf.setLength(0);
                            }
                            currentEvent = "message";
                        } else if (line.startsWith("event:")) {
                            currentEvent = line.substring("event:".length()).trim();
                        } else if (line.startsWith("data:")) {
                            dataBuf.append(line.substring("data:".length()).trim());
                        }
                    }
                    // flush 残余
                    if (dataBuf.length() > 0) {
                        emitter.send(SseEmitter.event().name(currentEvent).data(dataBuf.toString()));
                    }
                }

                // 保存 AI 回复到 MySQL（含 sources / is_rag / mode）
                if (fullAnswer.length() > 0) {
                    String sourcesJson = serializeSources(capturedSources);
                    saveMessage(userId, sessionId, "assistant", fullAnswer.toString(),
                            "online", capturedIsRag[0], sourcesJson, null);
                }

                emitter.complete();
            } catch (Exception e) {
                log.error("Stream proxy error", e);
                try {
                    emitter.send(SseEmitter.event()
                            .name("error")
                            .data("{\"message\":\"" + e.getMessage() + "\"}"));
                } catch (Exception ignored) {
                }
                emitter.completeWithError(e);
            }
        });

        return emitter;
    }

    /** 获取对话历史 */
    public List<ChatMessage> getHistory(Long userId, String sessionId) {
        return chatMessageRepository.findByUserIdAndSessionIdOrderByTimestampAsc(userId, sessionId);
    }

    /** 列出用户所有会话（按最后活跃时间倒序） */
    public List<Map<String, Object>> listSessions(Long userId) {
        List<String> sessionIds = chatMessageRepository.findDistinctSessionIdsByUserId(userId);
        List<Map<String, Object>> result = new ArrayList<>();
        for (String sid : sessionIds) {
            ChatMessage firstUser = chatMessageRepository.findFirstUserMessage(userId, sid);
            ChatMessage last = chatMessageRepository.findLastMessage(userId, sid);
            long count = chatMessageRepository.countByUserIdAndSessionId(userId, sid);
            String title = (firstUser != null && firstUser.getContent() != null)
                    ? truncate(firstUser.getContent(), 30) : ("会话 " + sid.substring(0, 8));
            long lastTs = (last != null) ? last.getTimestamp() : 0L;
            result.add(Map.of(
                    "sessionId", sid,
                    "title", title,
                    "messageCount", count,
                    "lastTimestamp", lastTs
            ));
        }
        // 按最后活跃时间倒序
        result.sort((a, b) -> Long.compare(
                ((Number) b.get("lastTimestamp")).longValue(),
                ((Number) a.get("lastTimestamp")).longValue()));
        return result;
    }

    /** 删除指定会话及其所有消息 */
    @org.springframework.transaction.annotation.Transactional
    public boolean deleteSession(Long userId, String sessionId) {
        int deleted = chatMessageRepository.deleteByUserIdAndSessionId(userId, sessionId);
        return deleted > 0;
    }

    private ChatMessage saveMessage(Long userId, String sessionId, String role,
                                     String content, String mode, boolean isRag,
                                     String sourcesJson, Long docId) {
        ChatMessage msg = ChatMessage.builder()
                .userId(userId)
                .sessionId(sessionId)
                .role(role.equals("user") ? ChatMessage.MessageRole.user : ChatMessage.MessageRole.assistant)
                .content(content)
                .mode(mode != null ? mode : "offline")
                .isRag(isRag)
                .sources(sourcesJson)
                .matchedDocId(docId)
                .timestamp(System.currentTimeMillis())
                .build();
        return chatMessageRepository.save(msg);
    }

    /** 把 SourceRef 列表序列化成 JSON 字符串，便于落库 sources 字段。 */
    private String serializeSources(List<ChatResponse.SourceRef> sources) {
        if (sources == null || sources.isEmpty()) return null;
        try {
            var arr = objectMapper.createArrayNode();
            for (ChatResponse.SourceRef s : sources) {
                var obj = objectMapper.createObjectNode();
                obj.put("doc_id", s.getDocId() == null ? "" : s.getDocId());
                obj.put("title", s.getTitle() == null ? "" : s.getTitle());
                obj.put("snippet", s.getSnippet() == null ? "" : s.getSnippet());
                if (s.getScore() != null) obj.put("score", s.getScore());
                arr.add(obj);
            }
            return objectMapper.writeValueAsString(arr);
        } catch (Exception e) {
            log.warn("serializeSources failed: {}", e.getMessage());
            return null;
        }
    }

    private String truncate(String text, int maxLen) {
        if (text == null) return "";
        return text.length() <= maxLen ? text : text.substring(0, maxLen) + "...";
    }
}
