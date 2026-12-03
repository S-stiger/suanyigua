package com.xiaoyan.feature.auth;

import com.xiaoyan.infra.cache.CacheStore;
import com.xiaoyan.common.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.security.SecureRandom;

/**
 * 邮箱验证码：发送与校验，验证码存放于可拔插缓存（默认内存，可选 Redis）。
 * 本地开发未配置邮件时验证码写日志并随接口返回；生产必须配置 SMTP 且关闭 dev-mode。
 */
@Service
public class VerificationCodeService {

    private static final Logger log = LoggerFactory.getLogger(VerificationCodeService.class);
    private static final String KEY_PREFIX = "code:";

    private final CacheStore cache;
    private final SecureRandom random = new SecureRandom();

    private final long ttlMillis;
    private final long resendMillis;
    private final boolean devMode;
    private final String mailHost;
    private final String mailFrom;
    private final ObjectProvider<JavaMailSender> mailSender;

    public VerificationCodeService(
            CacheStore cache,
            @Value("${app.auth.code-ttl-minutes:5}") long ttlMinutes,
            @Value("${app.auth.code-resend-seconds:60}") long resendSeconds,
            @Value("${app.auth.dev-mode:true}") boolean devMode,
            @Value("${spring.mail.host:}") String mailHost,
            @Value("${spring.mail.username:}") String mailFrom,
            ObjectProvider<JavaMailSender> mailSender) {
        this.cache = cache;
        this.ttlMillis = ttlMinutes * 60L * 1000L;
        this.resendMillis = resendSeconds * 1000L;
        this.devMode = devMode;
        this.mailHost = mailHost;
        this.mailFrom = mailFrom;
        this.mailSender = mailSender;
    }

    /** 发送验证码；dev-mode 下返回明文供本地联调，生产返回 null。 */
    public String send(String email) {
        long now = System.currentTimeMillis();
        String key = KEY_PREFIX + email;
        CodeEntry previous = CodeEntry.parse(cache.get(key));
        if (previous != null && now - previous.sentAt < resendMillis) {
            throw new BusinessException(429, "验证码发送过于频繁，请稍后再试");
        }
        String code = String.format("%06d", random.nextInt(1_000_000));
        CodeEntry entry = new CodeEntry(code, now + ttlMillis, now);
        cache.put(key, entry.serialize(), ttlMillis);

        if (StringUtils.hasText(mailHost)) {
            JavaMailSender sender = mailSender.getIfAvailable();
            if (sender == null) {
                cache.remove(key);
                throw new BusinessException(503, "邮件服务暂不可用");
            }
            try {
                SimpleMailMessage message = new SimpleMailMessage();
                if (StringUtils.hasText(mailFrom)) {
                    message.setFrom(mailFrom);
                }
                message.setTo(email);
                message.setSubject("算一卦 · 登录验证码");
                message.setText("您的登录验证码是：" + code + "\n有效期 5 分钟，请勿转发给他人。");
                sender.send(message);
            } catch (Exception e) {
                cache.remove(key);
                log.warn("验证码邮件发送失败 email={}", email, e);
                throw new BusinessException(503, "邮件发送失败，请稍后重试");
            }
            return null;
        }

        if (!devMode) {
            cache.remove(key);
            throw new BusinessException(503, "邮件服务未配置，请联系管理员");
        }
        log.info("[DEV] 邮箱验证码 email={} code={} cache={}", email, code, cache.backendName());
        return code;
    }

    /** 校验成功即消费验证码，防止重复使用。 */
    public boolean verify(String email, String code) {
        String key = KEY_PREFIX + email;
        CodeEntry entry = CodeEntry.parse(cache.get(key));
        if (entry == null || System.currentTimeMillis() > entry.expireAt) {
            cache.remove(key);
            return false;
        }
        if (!entry.code.equals(code)) {
            return false;
        }
        cache.remove(key);
        return true;
    }

    private static final class CodeEntry {
        private final String code;
        private final long expireAt;
        private final long sentAt;

        private CodeEntry(String code, long expireAt, long sentAt) {
            this.code = code;
            this.expireAt = expireAt;
            this.sentAt = sentAt;
        }

        private String serialize() {
            return code + "|" + expireAt + "|" + sentAt;
        }

        private static CodeEntry parse(String raw) {
            if (raw == null) {
                return null;
            }
            String[] parts = raw.split("\\|");
            if (parts.length != 3) {
                return null;
            }
            try {
                return new CodeEntry(parts[0], Long.parseLong(parts[1]), Long.parseLong(parts[2]));
            } catch (NumberFormatException e) {
                return null;
            }
        }
    }
}
