package com.xiaoyan.feature.auth;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.xiaoyan.infra.cache.CacheStore;
import com.xiaoyan.feature.auth.user.entity.SysUser;
import com.xiaoyan.feature.auth.user.mapper.UserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.sql.init.dependency.DependsOnDatabaseInitialization;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

/**
 * Token 持久化与缓存。
 * - 登录时写 user.token / token_expire_at，并写入缓存（Redis 或内存）；
 * - 项目启动时把库里有效的 token 灌入缓存，重启后无需重新登录；
 * - 缓存未命中时回查数据库并回填，避免缓存丢失导致掉登录。
 */
@Service
@DependsOnDatabaseInitialization
public class TokenStore {

    private static final Logger log = LoggerFactory.getLogger(TokenStore.class);
    private static final String KEY_PREFIX = "token:";

    private final UserMapper userMapper;
    private final CacheStore cache;
    private final TokenService tokenService;

    public TokenStore(UserMapper userMapper, CacheStore cache, TokenService tokenService) {
        this.userMapper = userMapper;
        this.cache = cache;
        this.tokenService = tokenService;
    }

    /** 项目启动：从数据库恢复有效 token 到缓存。 */
    @PostConstruct
    public void loadFromDatabase() {
        cache.clear();
        LocalDateTime now = LocalDateTime.now();
        List<SysUser> users = userMapper.selectList(new LambdaQueryWrapper<SysUser>()
                .isNotNull(SysUser::getToken)
                .gt(SysUser::getTokenExpireAt, now));
        for (SysUser user : users) {
            cache.put(KEY_PREFIX + user.getToken(), String.valueOf(user.getId()), ttl(user.getTokenExpireAt()));
        }
        log.info("已加载 {} 个有效 token 到 {} 缓存", users.size(), cache.backendName());
    }

    /** 签发新 token：替换旧 token、写库并写缓存。 */
    public void issue(Long userId, String token) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            return;
        }
        if (user.getToken() != null && !user.getToken().equals(token)) {
            cache.remove(KEY_PREFIX + user.getToken());
        }
        Long expireMillis = tokenService.expireAt(token);
        LocalDateTime expireAt = expireMillis == null
                ? LocalDateTime.now().plusDays(7)
                : LocalDateTime.ofInstant(Instant.ofEpochMilli(expireMillis), ZoneId.systemDefault());
        user.setToken(token);
        user.setTokenExpireAt(expireAt);
        userMapper.updateById(user);
        cache.put(KEY_PREFIX + token, String.valueOf(userId), ttl(expireAt));
    }

    /** 解析签名并查缓存；缓存缺失时回查数据库，仍有效则回填缓存。 */
    public Long resolve(String token) {
        Long uid = tokenService.parse(token);
        if (uid == null || token == null) {
            return null;
        }
        String cached = cache.get(KEY_PREFIX + token);
        if (cached != null) {
            try {
                return Long.valueOf(cached);
            } catch (NumberFormatException ignored) {
                cache.remove(KEY_PREFIX + token);
            }
        }
        SysUser user = userMapper.selectOne(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getToken, token));
        if (user == null || !uid.equals(user.getId())
                || Integer.valueOf(0).equals(user.getEnabled())
                || user.getTokenExpireAt() == null
                || user.getTokenExpireAt().isBefore(LocalDateTime.now())) {
            return null;
        }
        cache.put(KEY_PREFIX + token, String.valueOf(user.getId()), ttl(user.getTokenExpireAt()));
        return user.getId();
    }

    /** 退出登录：同时清除库与缓存中的 token。 */
    public void revoke(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            return;
        }
        if (user.getToken() != null) {
            cache.remove(KEY_PREFIX + user.getToken());
        }
        // updateById 默认忽略 null 字段，必须用 UpdateWrapper 显式置空
        userMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, userId)
                .set(SysUser::getToken, null)
                .set(SysUser::getTokenExpireAt, null));
    }

    public String backendName() {
        return cache.backendName();
    }

    private static long ttl(LocalDateTime expireAt) {
        return Math.max(0L, Duration.between(LocalDateTime.now(), expireAt).toMillis());
    }
}
