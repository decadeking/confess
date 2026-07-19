package com.xiaoyi.controller;

import com.xiaoyi.dto.ApiResponse;
import com.xiaoyi.dto.UserSettingRequest;
import com.xiaoyi.entity.UserSetting;
import com.xiaoyi.service.UserSettingService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/settings")
@RequiredArgsConstructor
public class SettingController {

    private final UserSettingService settingService;

    private Long getUserId(HttpServletRequest request) {
        return (Long) request.getAttribute("userId");
    }

    @GetMapping
    public ApiResponse<UserSetting> get(HttpServletRequest request) {
        UserSetting s = settingService.get(getUserId(request));
        // 脱敏：API Key 不返回明文
        if (s.getLlmApiKey() != null && !s.getLlmApiKey().isBlank()) {
            s.setLlmApiKey(maskKey(s.getLlmApiKey()));
        }
        return ApiResponse.success(s);
    }

    @PutMapping
    public ApiResponse<UserSetting> update(HttpServletRequest request,
                                            @RequestBody UserSettingRequest dto) {
        Long userId = getUserId(request);

        // 如果传入的 apiKey 是脱敏格式（包含 ***），保留原值
        String apiKey = dto.getLlmApiKey();
        if (apiKey != null && apiKey.contains("***")) {
            apiKey = settingService.getRaw(userId).getLlmApiKey();
        }

        UserSetting updateBody = UserSetting.builder()
                .llmApiKey(apiKey)
                .llmBaseUrl(dto.getLlmBaseUrl())
                .chatModel(dto.getChatModel())
                .embeddingModel(dto.getEmbeddingModel())
                .ragTopK(dto.getRagTopK())
                .temperature(dto.getTemperature())
                .build();

        UserSetting saved = settingService.update(userId, updateBody);
        saved.setLlmApiKey(maskKey(saved.getLlmApiKey()));
        return ApiResponse.success(saved);
    }

    private String maskKey(String key) {
        if (key == null || key.length() < 8) return "****";
        return key.substring(0, 4) + "****" + key.substring(key.length() - 4);
    }
}
