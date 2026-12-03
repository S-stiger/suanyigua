package com.xiaoyan.feature.auth;

import com.xiaoyan.feature.auth.dto.CodeRequest;
import com.xiaoyan.feature.auth.dto.CodeVO;
import com.xiaoyan.feature.auth.dto.LoginRequest;
import com.xiaoyan.feature.auth.dto.LoginVO;
import com.xiaoyan.common.ApiResponse;
import com.xiaoyan.feature.auth.user.entity.SysUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final VerificationCodeService verificationCodeService;
    private final AuthService authService;

    public AuthController(VerificationCodeService verificationCodeService, AuthService authService) {
        this.verificationCodeService = verificationCodeService;
        this.authService = authService;
    }

    /** 发送邮箱验证码；60 秒内重复请求会被限流。 */
    @PostMapping("/code")
    public ApiResponse<CodeVO> sendCode(@Valid @RequestBody CodeRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        String devCode = verificationCodeService.send(email);
        return ApiResponse.ok(new CodeVO(true, devCode));
    }

    /** 验证码正确即完成注册或登录，返回 7 天有效的 token。 */
    @PostMapping("/login")
    public ApiResponse<LoginVO> login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
        return ApiResponse.ok(authService.login(request.getEmail(), request.getCode(),
                request.getName(), clientIp(http)));
    }

    /** 判断邮箱是否已注册：新用户需要填名称，老用户不需要。 */
    @GetMapping("/check-email")
    public ApiResponse<Map<String, Object>> checkEmail(@RequestParam String email) {
        return ApiResponse.ok(authService.emailStatus(email));
    }

    /** 前端启动时判断登录态；未登录返回 code=401。 */
    @GetMapping("/me")
    public ApiResponse<Map<String, Object>> me() {
        SysUser user = authService.current();
        Map<String, Object> data = new HashMap<>();
        data.put("email", user.getEmail());
        data.put("name", user.getName());
        data.put("role", user.getRole());
        return ApiResponse.ok(data);
    }

    /** 退出登录：同时清除数据库与缓存中的 token。 */
    @PostMapping("/logout")
    public ApiResponse<Void> logout() {
        authService.logout();
        return ApiResponse.ok(null);
    }

    private static String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.trim().isEmpty()) {
            return forwarded.split(",")[0].trim();
        }
        String real = request.getHeader("X-Real-IP");
        if (real != null && !real.trim().isEmpty()) {
            return real.trim();
        }
        return request.getRemoteAddr();
    }
}
