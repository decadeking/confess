package com.xiaoyi.config;

import com.xiaoyi.entity.UserSetting;
import com.xiaoyi.repository.UserSettingRepository;
import com.xiaoyi.service.UserSettingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 应用启动后主动把所有用户设置同步推送到 FastAPI 内存缓存。
 * 这样 FastAPI 重启后仍能立即拿到用户的 API Key / 模型配置。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SettingsBootstrap {

    private final UserSettingRepository userSettingRepository;
    private final UserSettingService userSettingService;

    @EventListener(ApplicationReadyEvent.class)
    public void syncSettingsToFastAPI() {
        List<UserSetting> all = userSettingRepository.findAll();
        if (all.isEmpty()) {
            log.info("[SettingsBootstrap] 无用户设置需要同步");
            return;
        }
        for (UserSetting s : all) {
            try {
                userSettingService.update(s.getUserId(), s);
            } catch (Exception e) {
                log.warn("[SettingsBootstrap] 同步用户 {} 设置失败: {}", s.getUserId(), e.getMessage());
            }
        }
        log.info("[SettingsBootstrap] 已同步 {} 个用户设置到 FastAPI", all.size());
    }
}
