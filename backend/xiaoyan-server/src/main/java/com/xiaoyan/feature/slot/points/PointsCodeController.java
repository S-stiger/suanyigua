package com.xiaoyan.feature.slot.points;

import com.xiaoyan.feature.auth.AuthContext;
import com.xiaoyan.common.AdminGuard;
import com.xiaoyan.common.ApiResponse;
import com.xiaoyan.feature.slot.points.dto.CreateCodeRequest;
import com.xiaoyan.feature.slot.points.dto.PointsCodeVO;
import com.xiaoyan.feature.slot.points.dto.RedeemRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;
import java.util.Map;

/** 积分兑换码接口：生成/列表仅管理员，兑换任意已登录用户。 */
@RestController
@RequestMapping("/api/laohuji/codes")
public class PointsCodeController {

    private final PointsCodeService service;
    private final AdminGuard adminGuard;

    public PointsCodeController(PointsCodeService service, AdminGuard adminGuard) {
        this.service = service;
        this.adminGuard = adminGuard;
    }

    /** 管理员生成兑换码（可复制发给用户）。 */
    @PostMapping
    public ApiResponse<PointsCodeVO> generate(@Valid @RequestBody CreateCodeRequest request) {
        Long adminId = adminGuard.require().getId();
        return ApiResponse.ok(service.generate(adminId, request.getPoints()));
    }

    /** 管理员查看已生成兑换码及兑换状态。 */
    @GetMapping
    public ApiResponse<List<PointsCodeVO>> list() {
        adminGuard.require();
        return ApiResponse.ok(service.list());
    }

    /** 普通用户兑换。 */
    @PostMapping("/redeem")
    public ApiResponse<Map<String, Object>> redeem(@Valid @RequestBody RedeemRequest request) {
        return ApiResponse.ok(service.redeem(AuthContext.currentUserId(), request.getCode()));
    }
}
