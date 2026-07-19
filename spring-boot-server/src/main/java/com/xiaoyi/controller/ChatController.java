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

    /** 发送消息：根据 mode 分发离线/在线 */
    @PostMapping("/send")
    public ApiResponse<Map<String, Object>> send(HttpServletRequest request,
                                                  @Valid @RequestBody ChatRequest req) {
        Long userId = getUserId(request);
        String sessionId = req.getSessionId() != null ? req.getSessionId() : UUID.randomUUID().toString();

        ChatResponse resp;
        if ("online".equals(req.getMode())) {
            resp = chatService.handleOnline(userId, sessionId, req.getContent(), req.getHistory());
        } else {
            resp = chatService.handleOffline(userId, sessionId, req.getContent());
        }

        return ApiResponse.success(Map.of("message", resp));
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
}
