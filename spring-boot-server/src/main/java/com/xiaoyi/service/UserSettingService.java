package com.xiaoyi.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.xiaoyi.entity.UserSetting;
import com.xiaoyi.repository.UserSettingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserSettingService {

    private final UserSettingRepository repository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @org.springframework.beans.factory.annotation.Value("${fastapi.base-url:http://localhost:8000}")
    private String fastApiBaseUrl;

    public UserSetting get(Long userId) {
        return repository.findByUserId(userId).orElseGet(() -> defaultSetting(userId));
    }

    /** 不脱敏的原值（供内部使用） */
    public UserSetting getRaw(Long userId) {
        return repository.findByUserId(userId).orElseGet(() -> defaultSetting(userId));
    }

    @org.springframework.transaction.annotation.Transactional
    public UserSetting update(Long userId, UserSetting dto) {
        UserSetting existing = repository.findByUserId(userId)
                .orElseGet(() -> {
                    UserSetting s = defaultSetting(userId);
                    return repository.save(s);
                });

        if (dto.getLlmApiKey() != null) existing.setLlmApiKey(dto.getLlmApiKey());
        if (dto.getLlmBaseUrl() != null) existing.setLlmBaseUrl(dto.getLlmBaseUrl());
        if (dto.getChatModel() != null) existing.setChatModel(dto.getChatModel());
        if (dto.getEmbeddingModel() != null) existing.setEmbeddingModel(dto.getEmbeddingModel());
        if (dto.getRagTopK() != null) existing.setRagTopK(dto.getRagTopK());
        if (dto.getTemperature() != null) existing.setTemperature(dto.getTemperature());

        UserSetting saved = repository.save(existing);

        // 同步推送到 FastAPI 内存缓存
        pushToFastAPI(saved);
        return saved;
    }

    private UserSetting defaultSetting(Long userId) {
        return UserSetting.builder()
                .userId(userId)
                .llmApiKey("")
                .llmBaseUrl("https://api.deepseek.com")
                .chatModel("deepseek-chat")
                .embeddingModel("text-embedding-3-small")
                .ragTopK(5)
                .temperature(0.3)
                .build();
    }

    /** 通知 FastAPI 重新加载该用户的设置（FastAPI 端可选实现 /api/settings/reload） */
    private void pushToFastAPI(UserSetting setting) {
        Thread.startVirtualThread(() -> {
            try {
                ObjectNode body = objectMapper.createObjectNode();
                body.put("user_id", setting.getUserId());
                body.put("llm_api_key", setting.getLlmApiKey() == null ? "" : setting.getLlmApiKey());
                body.put("llm_base_url", setting.getLlmBaseUrl());
                body.put("chat_model", setting.getChatModel());
                body.put("embedding_model", setting.getEmbeddingModel());
                body.put("rag_top_k", setting.getRagTopK());
                body.put("temperature", setting.getTemperature());

                HttpClient client = HttpClient.newBuilder()
                        .version(HttpClient.Version.HTTP_1_1)
                        .connectTimeout(Duration.ofSeconds(3))
                        .build();
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(fastApiBaseUrl + "/api/settings/reload"))
                        .header("Content-Type", "application/json")
                        .timeout(Duration.ofSeconds(5))
                        .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                        .build();
                client.send(request, HttpResponse.BodyHandlers.ofString());
            } catch (Exception e) {
                log.debug("[Settings] FastAPI reload skipped: {}", e.getMessage());
            }
        });
    }
}
