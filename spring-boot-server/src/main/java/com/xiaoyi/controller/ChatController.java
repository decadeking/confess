package com.xiaoyi.controller;

import com.xiaoyi.dto.ApiResponse;
import com.xiaoyi.dto.ChatRequest;
import com.xiaoyi.dto.ChatResponse;
import com.xiaoyi.entity.ChatMessage;
import com.xiaoyi.service.ChatService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    private Long getUserId(HttpServletRequest request) {
        return (Long) request.getAttribute("userId");
    }

    /** 发送消息：根据 mode 分发离线/在线（同步） */
    @PostMapping("/send")
    public ApiResponse<Map<String, Object>> send(HttpServletRequest request,
                                                  @Valid @RequestBody ChatRequest req) {
        Long userId = getUserId(request);
        String sessionId = ensureSessionId(req.getSessionId());

        ChatResponse resp;
        if ("online".equals(req.getMode())) {
            resp = chatService.handleOnline(userId, sessionId, req.getContent(), req.getHistory());
        } else {
            resp = chatService.handleOffline(userId, sessionId, req.getContent());
        }

        return ApiResponse.success(Map.of("message", resp, "sessionId", sessionId, "mode", resp.getMode()));
    }

    /** 发送消息（流式）：仅在线模式生效；离线模式直接走同步 */
    @PostMapping(value = "/stream", produces = org.springframework.http.MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(HttpServletRequest request,
                              @Valid @RequestBody ChatRequest req) {
        Long userId = getUserId(request);
        String sessionId = ensureSessionId(req.getSessionId());

        if ("online".equals(req.getMode())) {
            return chatService.handleOnlineStream(userId, sessionId, req.getContent(), req.getHistory());
        } else {
            // 离线模式不支持流式：直接同步返回一次性事件
            SseEmitter emitter = new SseEmitter(60000L);
            Thread.startVirtualThread(() -> {
                try {
                    ChatResponse resp = chatService.handleOffline(userId, sessionId, req.getContent());
                    emitter.send(SseEmitter.event().name("meta").data(
                            "{\"is_rag\":false,\"sources\":[]}"));
                    emitter.send(SseEmitter.event().name("delta").data(
                            "{\"content\":" + quote(resp.getContent()) + "}"));
                    emitter.send(SseEmitter.event().name("done").data(
                            "{\"id\":\"" + resp.getId() + "\",\"timestamp\":" + resp.getTimestamp()
                                    + ",\"is_rag\":false,\"mode\":\"offline\"}"));
                    emitter.complete();
                } catch (Exception e) {
                    emitter.completeWithError(e);
                }
            });
            return emitter;
        }
    }

    /** 获取对话历史 */
    @GetMapping("/history")
    public ApiResponse<List<ChatMessage>> history(HttpServletRequest request,
                                                   @RequestParam(required = false) String sessionId) {
        Long userId = getUserId(request);
        if (sessionId == null) {
            return ApiResponse.success(List.of());
        }
        return ApiResponse.success(chatService.getHistory(userId, sessionId));
    }

    /** 新建会话：返回新 sessionId */
    @PostMapping("/sessions")
    public ApiResponse<Map<String, String>> newSession() {
        return ApiResponse.success(Map.of("sessionId", UUID.randomUUID().toString()));
    }

    /** 列出当前用户所有会话（按最后活跃时间倒序） */
    @GetMapping("/sessions")
    public ApiResponse<List<Map<String, Object>>> listSessions(HttpServletRequest request) {
        Long userId = getUserId(request);
        return ApiResponse.success(chatService.listSessions(userId));
    }

    /** 删除指定会话及其所有消息 */
    @DeleteMapping("/sessions/{sessionId}")
    public ApiResponse<Map<String, Object>> deleteSession(HttpServletRequest request,
                                                           @PathVariable String sessionId) {
        Long userId = getUserId(request);
        boolean ok = chatService.deleteSession(userId, sessionId);
        return ApiResponse.success(Map.of("deleted", ok, "sessionId", sessionId));
    }

    private String ensureSessionId(String sessionId) {
        return (sessionId == null || sessionId.isBlank()) ? UUID.randomUUID().toString() : sessionId;
    }

    private String quote(String text) {
        if (text == null) return "\"\"";
        StringBuilder sb = new StringBuilder("\"");
        for (char c : text.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
                }
            }
        }
        return sb.append("\"").toString();
    }
}
