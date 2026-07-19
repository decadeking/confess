package com.xiaoyi.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import java.util.List;

@Data
public class ChatRequest {
    @NotBlank(message = "消息内容不能为空")
    private String content;

    /** offline 或 online */
    @NotBlank
    private String mode;

    private String sessionId;

    private List<HistoryItem> history;

    @Data
    public static class HistoryItem {
        private String role;
        private String content;
    }
}
