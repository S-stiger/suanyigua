package com.xiaoyan.infra.cache;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** 默认后端：进程内存，无外部依赖。 */
@Component
public class MemoryCacheBackend implements CacheBackend {

    private final Map<String, Entry> entries = new ConcurrentHashMap<>();

    @Override
    public void put(String key, String value, long ttlMillis) {
        if (ttlMillis <= 0 || value == null) {
            return;
        }
        entries.put(key, new Entry(value, System.currentTimeMillis() + ttlMillis));
    }

    @Override
    public String get(String key) {
        Entry entry = entries.get(key);
        if (entry == null) {
            return null;
        }
        if (System.currentTimeMillis() > entry.expireAt) {
            entries.remove(key);
            return null;
        }
        return entry.value;
    }

    @Override
    public void remove(String key) {
        entries.remove(key);
    }

    @Override
    public void clear() {
        entries.clear();
    }

    @Override
    public String name() {
        return "memory";
    }

    private static final class Entry {
        private final String value;
        private final long expireAt;

        private Entry(String value, long expireAt) {
            this.value = value;
            this.expireAt = expireAt;
        }
    }
}
