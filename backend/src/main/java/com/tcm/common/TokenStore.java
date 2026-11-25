package com.tcm.common;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 令牌黑名单（退出登录后令牌立即失效）。
 *
 * 单机演示环境用进程内 Map，带过期时间戳，避免引入外部依赖；
 * 生产多实例部署时应改为 Redis（KEYS 与 TTL 同 remainSeconds），
 * application.yml 已预留 redis 配置。
 */
@Component
public class TokenStore {

    private final Map<String, Long> local = new ConcurrentHashMap<>();

    public void blacklist(String token, long seconds) {
        if (token == null || seconds <= 0) {
            return;
        }
        local.put(token, System.currentTimeMillis() + seconds * 1000);
        // 顺手清理已过期项，避免长期运行内存膨胀
        long now = System.currentTimeMillis();
        local.entrySet().removeIf(e -> e.getValue() < now);
    }

    public boolean isBlacklisted(String token) {
        Long expireAt = local.get(token);
        if (expireAt == null) {
            return false;
        }
        if (expireAt < System.currentTimeMillis()) {
            local.remove(token);
            return false;
        }
        return true;
    }
}
