package com.xiaoyi.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

/**
 * JWT 黑名单服务：用户登出 / 修改密码时把 token 写入 Redis，
 * 后续请求校验时拒绝黑名单中的 token。
 *
 * Key: jwt:blacklist:{token}
 * TTL: 与 JWT 剩余有效期一致，过期自动清理
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TokenBlacklistService {

    private final StringRedisTemplate redisTemplate;

    @Value("${jwt.expiration:86400000}")
    private long jwtExpirationMs;

    private static final String KEY_PREFIX = "jwt:blacklist:";

    /** 把 token 加入黑名单，TTL 与 JWT 一致 */
    public void blacklist(String token) {
        if (token == null || token.isBlank()) return;
        try {
            redisTemplate.opsForValue().set(
                    KEY_PREFIX + token,
                    "1",
                    jwtExpirationMs,
                    TimeUnit.MILLISECONDS);
            log.info("[Blacklist] token added to blacklist");
        } catch (Exception e) {
            log.warn("[Blacklist] failed to add token: {}", e.getMessage());
        }
    }

    /** 判断 token 是否在黑名单 */
    public boolean isBlacklisted(String token) {
        if (token == null || token.isBlank()) return false;
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(KEY_PREFIX + token));
        } catch (Exception e) {
            // Redis 不可用时降级为「不在黑名单」，避免阻断所有请求
            log.warn("[Blacklist] redis check failed, fallback=false: {}", e.getMessage());
            return false;
        }
    }
}
