package com.xiaoyi.dto;

import lombok.Data;

/**
 * 用户设置更新请求 DTO
 * 避免 UserSetting 实体作为 @RequestBody 暴露 id/userId/updatedAt 等内部字段
 */
@Data
public class UserSettingRequest {
    /** 传入脱敏格式（含 ***）表示保留原值 */
    private String llmApiKey;
    private String llmBaseUrl;
    private String chatModel;
    private String embeddingModel;
    private Integer ragTopK;
    private Double temperature;
}
