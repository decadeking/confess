package com.xiaoyi.controller;

import com.xiaoyi.dto.ApiResponse;
import com.xiaoyi.dto.LoginRequest;
import com.xiaoyi.dto.RegisterRequest;
import com.xiaoyi.entity.User;
import com.xiaoyi.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public ApiResponse<User> register(@Valid @RequestBody RegisterRequest req) {
        User user = authService.register(req.getUsername(), req.getPassword(), req.getNickname());
        return ApiResponse.success(user);
    }

    @PostMapping("/login")
    public ApiResponse<Map<String, String>> login(@Valid @RequestBody LoginRequest req) {
        String token = authService.login(req.getUsername(), req.getPassword());
        return ApiResponse.success(Map.of("token", token));
    }
}
