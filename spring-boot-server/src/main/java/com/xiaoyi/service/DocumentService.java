package com.xiaoyi.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.xiaoyi.entity.Document;
import com.xiaoyi.repository.DocumentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${fastapi.base-url:http://localhost:8000}")
    private String fastApiBaseUrl;

    @Value("${fastapi.timeout:120000}")
    private int fastApiTimeout;

    public List<Document> listByUser(Long userId) {
        return documentRepository.findByUserIdOrderByUpdatedAtDesc(userId);
    }

    public List<Document> listByCategory(Long userId, String category) {
        return documentRepository.findByUserIdAndCategoryOrderByUpdatedAtDesc(userId, category);
    }

    public List<String> categories(Long userId) {
        return documentRepository.findCategoriesByUserId(userId);
    }

    /** FastAPI 向量化成功/失败后回调，更新 documents 表状态。
     *  status: 1=成功 2=失败；chunkCount=分块数（失败时为 0）
     */
    @Transactional
    public boolean markVectorized(Long docId, Integer status, Integer chunkCount) {
        int rows = documentRepository.updateVectorizedStatus(
                docId,
                status == null ? 0 : status,
                chunkCount == null ? 0 : chunkCount);
        if (rows > 0) {
            log.info("[Document] 向量化状态已更新 docId={} status={} chunks={}",
                    docId, status, chunkCount);
        } else {
            log.warn("[Document] 更新向量化状态失败：docId={} 不存在", docId);
        }
        return rows > 0;
    }

    @Transactional
    public Document create(Long userId, String title, String content, String category, String tags) {
        Document doc = Document.builder()
                .userId(userId)
                .title(title != null ? title : "未命名文档")
                .content(content != null ? content : "")
                .category(category)
                .tags(tags)
                .sourceType("manual")
                .build();
        Document saved = documentRepository.save(doc);

        // 异步向量化入 pgvector（失败不影响主流程）
        embedAsync(saved, "document");
        return saved;
    }

    @Transactional
    public Document update(Long userId, Long id, String title, String content,
                            String category, String tags) {
        Document doc = documentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("文档不存在"));
        if (!doc.getUserId().equals(userId)) {
            throw new RuntimeException("无权操作此文档");
        }
        if (title != null) doc.setTitle(title);
        if (content != null) doc.setContent(content);
        if (category != null) doc.setCategory(category);
        if (tags != null) doc.setTags(tags);
        Document saved = documentRepository.save(doc);

        embedAsync(saved, "document");
        return saved;
    }

    @Transactional
    public void delete(Long userId, Long id) {
        Document doc = documentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("文档不存在"));
        if (!doc.getUserId().equals(userId)) {
            throw new RuntimeException("无权操作此文档");
        }
        // 同步通知 FastAPI 删除向量分片（失败不阻塞删除）
        try {
            callFastAPIDelete("/api/documents/" + userId + "/" + id + "/embeddings");
        } catch (Exception e) {
            log.warn("删除向量分片失败，忽略: {}", e.getMessage());
        }
        documentRepository.delete(doc);
    }

    /** 异步调用 FastAPI 向量化接口 */
    private void embedAsync(Document doc, String sourceType) {
        Thread.startVirtualThread(() -> {
            try {
                ObjectNode body = objectMapper.createObjectNode();
                body.put("user_id", doc.getUserId());
                body.put("document_id", doc.getId());
                body.put("title", doc.getTitle());
                body.put("content", doc.getContent() == null ? "" : doc.getContent());
                body.put("category", doc.getCategory() == null ? sourceType : doc.getCategory());
                body.put("tags", doc.getTags() == null ? "" : doc.getTags());

                String endpoint = "note".equals(sourceType) ? "/api/notes/embed" : "/api/documents/embed";

                HttpClient client = HttpClient.newBuilder()
                        .version(HttpClient.Version.HTTP_1_1)
                        .connectTimeout(Duration.ofSeconds(10))
                        .build();
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(fastApiBaseUrl + endpoint))
                        .header("Content-Type", "application/json")
                        .timeout(Duration.ofMillis(fastApiTimeout))
                        .POST(HttpRequest.BodyPublishers.ofString(
                                objectMapper.writeValueAsString(body),
                                java.nio.charset.StandardCharsets.UTF_8))
                        .build();
                HttpResponse<String> resp = client.send(request, HttpResponse.BodyHandlers.ofString());
                if (resp.statusCode() == 200) {
                    log.info("[Document] 向量化成功 docId={}, body={}", doc.getId(), resp.body());
                } else {
                    log.warn("[Document] 向量化失败 docId={}, status={}, body={}",
                            doc.getId(), resp.statusCode(), resp.body());
                }
            } catch (Exception e) {
                log.warn("[Document] 向量化调用异常 docId={}: {}", doc.getId(), e.getMessage());
            }
        });
    }

    private void callFastAPIDelete(String path) throws Exception {
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(fastApiBaseUrl + path))
                .timeout(Duration.ofSeconds(15))
                .DELETE()
                .build();
        client.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
