package com.suanyigua.auth;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.suanyigua.auth.dto.LoginVO;
import com.suanyigua.common.BusinessException;
import com.suanyigua.user.entity.SysUser;
import com.suanyigua.user.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

/** 验证码登录：首次登录即注册，注册与登录是同一步。 */
@Service
public class AuthService {

    private final UserMapper userMapper;
    private final TokenService tokenService;
    private final TokenStore tokenStore;
    private final VerificationCodeService verificationCodeService;
    private final Set<String> adminEmails;

    public AuthService(UserMapper userMapper, TokenService tokenService, TokenStore tokenStore,
                       VerificationCodeService verificationCodeService,
                       @Value("${app.admin.emails:}") String adminEmails) {
        this.userMapper = userMapper;
        this.tokenService = tokenService;
        this.tokenStore = tokenStore;
        this.verificationCodeService = verificationCodeService;
        this.adminEmails = Arrays.stream(adminEmails.split(","))
                .map(String::trim).filter(s -> !s.isEmpty()).map(String::toLowerCase)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    @Transactional(rollbackFor = Exception.class)
    public LoginVO login(String email, String code, String ip) {
        if (!verificationCodeService.verify(email, code)) {
            throw new BusinessException(400, "验证码错误或已过期");
        }
        String normalized = email.trim().toLowerCase();
        SysUser user = userMapper.selectOne(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getEmail, normalized));
        if (user == null) {
            user = new SysUser();
            user.setEmail(normalized);
            user.setEnabled(1);
            user.setRole(adminEmails.contains(normalized) ? "ADMIN" : "USER");
            user.setIp(ip);
            user.setLastLoginAt(LocalDateTime.now());
            userMapper.insert(user);
        } else {
            if (Integer.valueOf(0).equals(user.getEnabled())) {
                throw new BusinessException(403, "账号已停用，请联系管理员");
            }
            // 白名单邮箱每次登录同步为管理员，便于配好环境变量后立即生效
            if (adminEmails.contains(normalized) && !"ADMIN".equals(user.getRole())) {
                user.setRole("ADMIN");
            }
            user.setIp(ip);
            user.setLastLoginAt(LocalDateTime.now());
            userMapper.updateById(user);
        }
        String token = tokenService.create(user.getId());
        tokenStore.issue(user.getId(), token);
        return new LoginVO(token, user.getEmail(), user.getRole());
    }

    public void logout() {
        Long userId = AuthContext.currentUserId();
        if (userId != null) {
            tokenStore.revoke(userId);
        }
    }

    public SysUser current() {
        Long userId = AuthContext.currentUserId();
        if (userId == null) {
            throw new BusinessException(401, "请先登录");
        }
        SysUser user = userMapper.selectById(userId);
        if (user == null || Integer.valueOf(0).equals(user.getEnabled())) {
            throw new BusinessException(401, "登录已失效，请重新登录");
        }
        return user;
    }
}
