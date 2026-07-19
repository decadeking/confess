package com.xiaoyi.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "user_settings")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserSetting {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, unique = true)
    private Long userId;

    /** LLM API Key（密文存储由 Service 层处理；此处简化为明文） */
    @Column(name = "llm_api_key", length = 255)
    private String llmApiKey;

    /** LLM 基础地址 */
    @Column(name = "llm_base_url", length = 255)
    private String llmBaseUrl;

    /** 聊天模型名 */
    @Column(name = "chat_model", length = 100)
    private String chatModel;

    /** Embedding 模型名 */
    @Column(name = "embedding_model", length = 100)
    private String embeddingModel;

    /** RAG top-k */
    @Column(name = "rag_top_k")
    private Integer ragTopK;

    /** 温度 */
    @Column(name = "temperature")
    private Double temperature;

    @Column(name = "updated_at")
    private java.time.LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    protected void onUpdate() {
        updatedAt = java.time.LocalDateTime.now();
    }
}
