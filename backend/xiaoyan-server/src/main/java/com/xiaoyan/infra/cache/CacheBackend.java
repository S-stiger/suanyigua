package com.xiaoyan.infra.cache;

/** 缓存后端抽象：验证码与登录 token 共用。 */
public interface CacheBackend {

    void put(String key, String value, long ttlMillis);

    String get(String key);

    void remove(String key);

    void clear();

    String name();
}
