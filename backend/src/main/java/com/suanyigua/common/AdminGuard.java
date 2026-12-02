package com.suanyigua.common;

import com.suanyigua.auth.AuthContext;
import com.suanyigua.user.entity.SysUser;
import com.suanyigua.user.mapper.UserMapper;
import org.springframework.stereotype.Component;

/** 管理员权限校验：登录用户 role 必须为 ADMIN。 */
@Component
public class AdminGuard {

    private final UserMapper userMapper;

    public AdminGuard(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    public SysUser require() {
        Long userId = AuthContext.currentUserId();
        if (userId == null) {
            throw new BusinessException(401, "请先登录");
        }
        SysUser user = userMapper.selectById(userId);
        if (user == null || !"ADMIN".equals(user.getRole())) {
            throw new BusinessException(403, "需要管理员权限");
        }
        return user;
    }
}
