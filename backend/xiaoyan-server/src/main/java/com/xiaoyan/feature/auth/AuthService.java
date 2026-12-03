package com.xiaoyan.feature.auth;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiaoyan.feature.auth.dto.LoginVO;
import com.xiaoyan.common.BusinessException;
import com.xiaoyan.feature.slot.account.entity.LaohujiAccount;
import com.xiaoyan.feature.slot.account.mapper.LaohujiAccountMapper;
import com.xiaoyan.feature.slot.config.SlotConfigService;
import com.xiaoyan.feature.auth.user.entity.SysUser;
import com.xiaoyan.feature.auth.user.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** 验证码登录：首次登录即注册，注册与登录是同一步。 */
@Service
public class AuthService {

    private final UserMapper userMapper;
    private final TokenService tokenService;
    private final TokenStore tokenStore;
    private final VerificationCodeService verificationCodeService;
    private final LaohujiAccountMapper accountMapper;
    private final SlotConfigService configService;
    private final Set<String> adminEmails;

    public AuthService(UserMapper userMapper, TokenService tokenService, TokenStore tokenStore,
                       VerificationCodeService verificationCodeService,
                       LaohujiAccountMapper accountMapper, SlotConfigService configService,
                       @Value("${app.admin.emails:}") String adminEmails) {
        this.userMapper = userMapper;
        this.tokenService = tokenService;
        this.tokenStore = tokenStore;
        this.verificationCodeService = verificationCodeService;
        this.accountMapper = accountMapper;
        this.configService = configService;
        this.adminEmails = Arrays.stream(adminEmails.split(","))
                .map(String::trim).filter(s -> !s.isEmpty()).map(String::toLowerCase)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    @Transactional(rollbackFor = Exception.class)
    public LoginVO login(String email, String code, String name, String ip) {
        if (!verificationCodeService.verify(email, code)) {
            throw new BusinessException(400, "验证码错误或已过期");
        }
        String displayName = name == null ? "" : name.trim();
        if (displayName.length() > 32) {
            throw new BusinessException(400, "名称不能超过 32 个字");
        }
        String normalized = email.trim().toLowerCase();
        SysUser user = userMapper.selectOne(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getEmail, normalized));
        if (user == null) {
            if (displayName.isEmpty()) {
                throw new BusinessException(400, "首次注册请填写名称");
            }
            user = new SysUser();
            user.setEmail(normalized);
            user.setName(displayName);
            user.setEnabled(1);
            user.setRole(adminEmails.contains(normalized) ? "ADMIN" : "USER");
            user.setIp(ip);
            user.setLastLoginAt(LocalDateTime.now());
            userMapper.insert(user);
            // 注册即建积分账户，按当前配置赠送初始积分（默认 20）
            LaohujiAccount account = new LaohujiAccount();
            account.setUserId(user.getId());
            account.setPoints(configService.current().economy.initialPoints);
            accountMapper.insert(account);
        } else {
            if (Integer.valueOf(0).equals(user.getEnabled())) {
                throw new BusinessException(403, "账号已停用，请联系管理员");
            }
            // 白名单邮箱每次登录同步为管理员，便于配好环境变量后立即生效
            if (adminEmails.contains(normalized) && !"ADMIN".equals(user.getRole())) {
                user.setRole("ADMIN");
            }
            // 已注册用户在登录时填了名称则更新；留空表示沿用原名称（兼容老账号）
            if (!displayName.isEmpty()) {
                user.setName(displayName);
            }
            user.setIp(ip);
            user.setLastLoginAt(LocalDateTime.now());
            userMapper.updateById(user);
        }
        String token = tokenService.create(user.getId());
        tokenStore.issue(user.getId(), token);
        return new LoginVO(token, user.getEmail(), user.getName(), user.getRole());
    }

    /** 判断邮箱是否已注册，供登录弹窗决定是否显示名称输入。 */
    public Map<String, Object> emailStatus(String email) {
        String normalized = email == null ? "" : email.trim().toLowerCase();
        boolean registered = false;
        if (!normalized.isEmpty()) {
            registered = userMapper.selectOne(
                    new LambdaQueryWrapper<SysUser>().eq(SysUser::getEmail, normalized)) != null;
        }
        Map<String, Object> data = new HashMap<>();
        data.put("registered", registered);
        return data;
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
