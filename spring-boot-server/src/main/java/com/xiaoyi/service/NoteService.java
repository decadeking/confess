package com.xiaoyi.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.xiaoyi.entity.Note;
import com.xiaoyi.repository.NoteRepository;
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
public class NoteService {

    private final NoteRepository noteRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${fastapi.base-url:http://localhost:8000}")
    private String fastApiBaseUrl;

    @Value("${fastapi.timeout:120000}")
    private int fastApiTimeout;

    public List<Note> listNotes(Long userId) {
        return noteRepository.findByUserIdOrderByUpdatedAtDesc(userId);
    }

    @Transactional
    public Note createNote(Long userId, String title, String content) {
        Note note = Note.builder()
                .userId(userId)
                .title(title != null ? title : "未命名笔记")
                .content(content)
                .build();
        Note saved = noteRepository.save(note);

        // 异步向量化入 pgvector
        embedAsync(saved);
        return saved;
    }

    @Transactional
    public Note updateNote(Long userId, Long noteId, String title, String content) {
        Note note = noteRepository.findById(noteId)
                .orElseThrow(() -> new RuntimeException("笔记不存在"));
        if (!note.getUserId().equals(userId)) {
            throw new RuntimeException("无权操作此笔记");
        }
        if (title != null) note.setTitle(title);
        if (content != null) note.setContent(content);
        Note saved = noteRepository.save(note);

        // 内容变化后重新向量化
        embedAsync(saved);
        return saved;
    }

    @Transactional
    public void deleteNote(Long userId, Long noteId) {
        Note note = noteRepository.findById(noteId)
                .orElseThrow(() -> new RuntimeException("笔记不存在"));
        if (!note.getUserId().equals(userId)) {
            throw new RuntimeException("无权操作此笔记");
        }
        // 通知 FastAPI 删除向量分片
        try {
            callFastAPIDelete("/api/documents/" + userId + "/" + noteId + "/embeddings");
        } catch (Exception e) {
            log.warn("删除笔记向量分片失败，忽略: {}", e.getMessage());
        }
        noteRepository.delete(note);
    }

    /** 异步调用 FastAPI 把笔记内容向量化入 pgvector */
    private void embedAsync(Note note) {
        if (note.getContent() == null || note.getContent().isBlank()) {
            return;
        }
        Thread.startVirtualThread(() -> {
            try {
                ObjectNode body = objectMapper.createObjectNode();
                body.put("user_id", note.getUserId());
                body.put("document_id", note.getId());
                body.put("title", note.getTitle());
                body.put("content", note.getContent());
                body.put("category", "note");
                body.put("tags", "");

                HttpClient client = HttpClient.newBuilder()
                        .version(HttpClient.Version.HTTP_1_1)
                        .connectTimeout(Duration.ofSeconds(10))
                        .build();
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(fastApiBaseUrl + "/api/notes/embed"))
                        .header("Content-Type", "application/json")
                        .timeout(Duration.ofMillis(fastApiTimeout))
                        .POST(HttpRequest.BodyPublishers.ofString(
                                objectMapper.writeValueAsString(body),
                                java.nio.charset.StandardCharsets.UTF_8))
                        .build();
                HttpResponse<String> resp = client.send(request, HttpResponse.BodyHandlers.ofString());
                if (resp.statusCode() == 200) {
                    log.info("[Note] 笔记向量化成功 noteId={}", note.getId());
                } else {
                    log.warn("[Note] 笔记向量化失败 noteId={} status={} body={}",
                            note.getId(), resp.statusCode(), resp.body());
                }
            } catch (Exception e) {
                log.warn("[Note] 笔记向量化调用异常 noteId={}: {}", note.getId(), e.getMessage());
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
