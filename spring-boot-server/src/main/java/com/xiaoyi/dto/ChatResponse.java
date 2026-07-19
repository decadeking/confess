package com.xiaoyi.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatResponse {
    private String id;
    private String role;
    private String content;
    private Long timestamp;
    private String mode;
    private Boolean isRag;
    private java.util.List<SourceRef> sources;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SourceRef {
        private String docId;
        private String title;
        private String snippet;
        private Double score;
    }
}
