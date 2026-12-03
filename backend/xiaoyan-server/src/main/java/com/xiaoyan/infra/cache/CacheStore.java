package com.xiaoyan.infra.cache;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;

/**
 * 统一缓存入口。
 * mode=memory（默认）：始终内存；
 * mode=redis：优先 Redis，探测失败回落内存；
 * mode=auto：探测到 Redis 就用 Redis，否则内存。
 */
@Component
public class CacheStore {

    private static final Logger log = LoggerFactory.getLogger(CacheStore.class);

    private final String mode;
    private final MemoryCacheBackend memory;
    private final RedisCacheBackend redis;
    private CacheBackend backend;

    public CacheStore(@Value("${app.cache.type:memory}") String mode,
                      MemoryCacheBackend memory,
                      RedisCacheBackend redis) {
        this.mode = mode == null ? "memory" : mode.trim().toLowerCase();
        this.memory = memory;
        this.redis = redis;
    }

    @PostConstruct
    public void init() {
        if ("redis".equals(mode) || "auto".equals(mode)) {
            if (redis.available()) {
                backend = redis;
                log.info("缓存后端：Redis");
                return;
            }
            log.warn("缓存后端：Redis 不可用（mode={}），已回落到内存", mode);
        }
        backend = memory;
        log.info("缓存后端：内存");
    }

    public void put(String key, String value, long ttlMillis) {
        backend.put(key, value, ttlMillis);
    }

    public String get(String key) {
        return backend.get(key);
    }

    public void remove(String key) {
        backend.remove(key);
    }

    public void clear() {
        backend.clear();
    }

    public String backendName() {
        return backend.name();
    }

    /** 供测试或运行时切换：传入 null 恢复配置决定的默认后端。 */
    public void useBackend(CacheBackend candidate) {
        backend = candidate == null ? memory : candidate;
    }
}
