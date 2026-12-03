package com.xiaoyan;

import com.xiaoyan.infra.cache.CacheStore;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

@SpringBootTest
class CacheStoreTest {

    @Autowired
    private CacheStore cache;

    @Test
    void memoryBackendWorks() {
        // 测试配置 app.cache.type=memory，不依赖 Redis
        assertEquals("memory", cache.backendName());
        cache.put("test:key", "value", 5000);
        assertEquals("value", cache.get("test:key"));
        cache.remove("test:key");
        assertNull(cache.get("test:key"));
    }
}
