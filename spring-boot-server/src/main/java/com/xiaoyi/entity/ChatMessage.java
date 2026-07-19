package com.xiaoyi.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.LocalDateTime;

@Entity
@Table(name = "chat_messages")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatMessage {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "session_id", nullable = false, length = 64)
    private String sessionId;

    @Column(nullable = false, length = 10)
    @Enumerated(EnumType.STRING)
    private MessageRole role;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    /** online=在线（含 RAG / 直聊） / offline=断网兜底 */
    @Column(nullable = false, length = 10)
    @Builder.Default
    private String mode = "offline";

    /** 是否经过 RAG 检索：false=否 true=是 */
    @Column(name = "is_rag", nullable = false)
    @Builder.Default
    private Boolean isRag = false;

    /** RAG 命中的来源分片 JSON 字符串：[{doc_id,title,snippet,score}] */
    @Column(columnDefinition = "JSON")
    @JdbcTypeCode(SqlTypes.JSON)
    private String sources;

    @Column(name = "matched_doc_id")
    private Long matchedDocId;

    @Column(nullable = false)
    private Long timestamp;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    public enum MessageRole {
        user, assistant
    }

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
