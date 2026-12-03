package com.xiaoyan.feature.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

/**
 * 无状态登录令牌：base64url(载荷).base64url(HMAC-SHA256)。
 * 有效期默认 7 天，不额外建会话表，三张业务表保持不变。
 */
@Service
public class TokenService {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final byte[] secret;
    private final long tokenDays;

    public TokenService(@Value("${app.auth.token-secret}") String secret,
                        @Value("${app.auth.token-days:7}") long tokenDays) {
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.tokenDays = tokenDays;
    }

    public String create(Long userId) {
        long now = System.currentTimeMillis();
        return createWithExpiry(userId, now + tokenDays * 24L * 60L * 60L * 1000L);
    }

    /** 主要用于测试过期 Token 的解析行为。 */
    public String createWithExpiry(Long userId, long expireAtMillis) {
        long now = System.currentTimeMillis();
        Map<String, Object> payload = new HashMap<>();
        payload.put("uid", userId);
        payload.put("iat", now);
        payload.put("exp", expireAtMillis);
        try {
            String body = encoder().encodeToString(objectMapper.writeValueAsBytes(payload));
            return body + "." + encoder().encodeToString(sign(body));
        } catch (Exception e) {
            throw new IllegalStateException("令牌生成失败", e);
        }
    }

    /** 从载荷读取过期时间（毫秒），不校验签名；用于缓存 TTL 与数据库落库。 */
    public Long expireAt(String token) {
        if (token == null) {
            return null;
        }
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 2) {
                return null;
            }
            @SuppressWarnings("unchecked")
            Map<String, Object> payload = objectMapper.readValue(decoder().decode(parts[0]), Map.class);
            Object exp = payload.get("exp");
            return exp instanceof Number ? ((Number) exp).longValue() : null;
        } catch (Exception e) {
            return null;
        }
    }

    /** 解析成功返回用户 id；无效、被篡改或过期返回 null。 */
    public Long parse(String token) {
        if (token == null || token.isEmpty()) {
            return null;
        }
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 2) {
                return null;
            }
            byte[] expected = sign(parts[0]);
            byte[] actual = decoder().decode(parts[1]);
            if (!MessageDigest.isEqual(expected, actual)) {
                return null;
            }
            @SuppressWarnings("unchecked")
            Map<String, Object> payload = objectMapper.readValue(decoder().decode(parts[0]), Map.class);
            Object exp = payload.get("exp");
            Object uid = payload.get("uid");
            if (!(exp instanceof Number) || !(uid instanceof Number)) {
                return null;
            }
            if (((Number) exp).longValue() <= System.currentTimeMillis()) {
                return null;
            }
            return ((Number) uid).longValue();
        } catch (Exception e) {
            return null;
        }
    }

    private byte[] sign(String body) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret, "HmacSHA256"));
        return mac.doFinal(body.getBytes(StandardCharsets.UTF_8));
    }

    private static Base64.Encoder encoder() {
        return Base64.getUrlEncoder().withoutPadding();
    }

    private static Base64.Decoder decoder() {
        return Base64.getUrlDecoder();
    }
}
