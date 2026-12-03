package com.xiaoyan;

import com.xiaoyan.infra.cache.CacheStore;
import com.xiaoyan.infra.cache.RedisCacheBackend;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** 无论本机是否安装 Redis，auto 模式都应选择当前可用的后端。 */
@SpringBootTest(properties = "app.cache.type=auto")
class CacheAutoModeTest {

    @Autowired
    private CacheStore cache;

    @Autowired
    private RedisCacheBackend redis;

    @Test
    void autoChoosesAvailableBackend() {
        String expected = redis.available() ? "redis" : "memory";
        assertEquals(expected, cache.backendName());
    }
}
