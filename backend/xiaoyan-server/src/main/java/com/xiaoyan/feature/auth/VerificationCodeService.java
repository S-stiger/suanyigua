package com.xiaoyan.feature.auth;

import com.xiaoyan.infra.cache.CacheStore;
import com.xiaoyan.common.BusinessException;
import javax.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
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

    private final long ttlMinutes;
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
        this.ttlMinutes = ttlMinutes;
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
                MimeMessage message = sender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
                if (StringUtils.hasText(mailFrom)) {
                    helper.setFrom(mailFrom);
                }
                helper.setTo(email);
                helper.setSubject("小严 登录验证码");
                helper.setText(buildCodeMailHtml(code), true);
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

    /** 验证码邮件 HTML：宣纸色系 + 朱砂印章，兼容主流邮件客户端的内联样式。 */
    private String buildCodeMailHtml(String code) {
        return "<div style=\"margin:0;padding:24px 12px;background:#F7F4ED;font-family:-apple-system,"
                + "BlinkMacSystemFont,'PingFang SC','Microsoft YaHei',sans-serif;color:#2B2B2B;\">"
                + "<div style=\"max-width:520px;margin:0 auto;padding:28px 26px;background:#FFFDF8;"
                + "border:1px solid #E5DFD3;border-radius:18px;box-shadow:0 12px 32px rgba(43,43,43,.08);\">"
                + "<div style=\"width:44px;height:44px;margin:0 auto 14px;border-radius:12px;background:#A83232;"
                + "color:#FFFDF8;text-align:center;line-height:44px;font-family:serif;font-size:24px;\">严</div>"
                + "<h2 style=\"margin:0 0 6px;text-align:center;font-family:serif;font-size:22px;letter-spacing:4px;\">小严漂亮</h2>"
                + "<p style=\"margin:0 0 22px;text-align:center;font-size:12px;color:#9A9A9A;letter-spacing:2px;\">一器一用 · 各从其时</p>"
                + "<p style=\"margin:0 0 14px;font-size:14px;line-height:1.8;\">你好，我们收到了使用 <b>小严</b> 登录的请求。</p>"
                + "<div style=\"margin:18px 0;padding:18px 12px;text-align:center;background:#FBF6E9;"
                + "border:1px dashed #D8C9A8;border-radius:14px;\">"
                + "<div style=\"font-size:12px;color:#6B6B6B;letter-spacing:2px;\">本次登录验证码</div>"
                + "<div style=\"margin-top:8px;font-size:34px;letter-spacing:10px;font-weight:700;color:#A83232;"
                + "font-family:'Courier New',monospace;\">" + code + "</div>"
                + "</div>"
                + "<p style=\"margin:0 0 8px;font-size:13px;line-height:1.8;color:#6B6B6B;\">有效期 "
                + ttlMinutes + " 分钟，请勿转发给他人。若非本人操作，请忽略本邮件。</p>"
                + "<div style=\"margin-top:22px;padding-top:14px;border-top:1px solid #E5DFD3;text-align:center;"
                + "font-size:11px;color:#9A9A9A;letter-spacing:1px;\">小严漂亮 · 个人研究学习用途</div>"
                + "</div></div>";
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
