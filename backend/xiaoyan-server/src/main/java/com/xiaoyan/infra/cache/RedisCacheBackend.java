package com.xiaoyan.infra.cache;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.concurrent.TimeUnit;

/** 可选后端：检测到 Redis 可用时使用；不可用时由 CacheStore 回落到内存。 */
@Component
public class RedisCacheBackend implements CacheBackend {

    private final StringRedisTemplate template;
    private final String prefix;

    public RedisCacheBackend(StringRedisTemplate template,
                             @Value("${app.cache.redis-prefix:xiaoyan:}") String prefix) {
        this.template = template;
        this.prefix = prefix == null ? "" : prefix;
    }

    /** 启动时探测；任何异常都视为不可用。 */
    public boolean available() {
        RedisConnectionFactory factory = template.getConnectionFactory();
        if (factory == null) {
            return false;
        }
        RedisConnection connection = null;
        try {
            connection = factory.getConnection();
            return "PONG".equalsIgnoreCase(connection.ping());
        } catch (Exception e) {
            return false;
        } finally {
            if (connection != null) {
                try {
                    connection.close();
                } catch (Exception ignored) {
                    // ignore
                }
            }
        }
    }

    @Override
    public void put(String key, String value, long ttlMillis) {
        if (ttlMillis <= 0 || value == null) {
            return;
        }
        template.opsForValue().set(prefix + key, value, ttlMillis, TimeUnit.MILLISECONDS);
    }

    @Override
    public String get(String key) {
        return template.opsForValue().get(prefix + key);
    }

    @Override
    public void remove(String key) {
        template.delete(prefix + key);
    }

    @Override
    public void clear() {
        Set<String> keys = template.keys(prefix + "*");
        if (keys != null && !keys.isEmpty()) {
            template.delete(keys);
        }
    }

    @Override
    public String name() {
        return "redis";
    }
}
