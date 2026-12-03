package com.xiaoyan.feature.auth;

import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;

/** 当前请求登录身份，由 AuthInterceptor 写入。 */
public final class AuthContext {

    public static final String ATTR_USER_ID = "xiaoyan.userId";

    private AuthContext() {
    }

    public static Long currentUserId() {
        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return null;
        }
        HttpServletRequest request = attributes.getRequest();
        Object value = request.getAttribute(ATTR_USER_ID);
        return value instanceof Long ? (Long) value : null;
    }
}
