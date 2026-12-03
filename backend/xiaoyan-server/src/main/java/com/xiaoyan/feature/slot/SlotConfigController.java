package com.xiaoyan.feature.slot;

import com.xiaoyan.common.AdminGuard;
import com.xiaoyan.common.ApiResponse;
import com.xiaoyan.feature.slot.config.SlotConfig;
import com.xiaoyan.feature.slot.config.SlotConfigService;
import com.xiaoyan.feature.slot.engine.SlotEngine;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/** 游戏参数配置：所有人可读（前端每局开始前拉取），仅管理员可写。 */
@RestController
@RequestMapping("/api/laohuji/config")
public class SlotConfigController {

    private final SlotConfigService configService;
    private final AdminGuard adminGuard;

    public SlotConfigController(SlotConfigService configService, AdminGuard adminGuard) {
        this.configService = configService;
        this.adminGuard = adminGuard;
    }

    /** 当前生效配置（含版本号），前端据此渲染灯盘/赔率。 */
    @GetMapping
    public ApiResponse<SlotConfig> get() {
        return ApiResponse.ok(configService.current());
    }

    /** 管理员保存配置：写库 + 清缓存，下一局立即生效。 */
    @PutMapping
    public ApiResponse<SlotConfig> save(@RequestBody SlotConfig config) {
        Long adminId = adminGuard.require().getId();
        return ApiResponse.ok(configService.save(config, adminId));
    }

    /** 重置为默认配置（管理员）。 */
    @PostMapping("/reset")
    public ApiResponse<SlotConfig> reset() {
        Long adminId = adminGuard.require().getId();
        try {
            SlotConfig defaults = new com.fasterxml.jackson.databind.ObjectMapper()
                    .readValue(SlotConfigService.DEFAULT_JSON, SlotConfig.class);
            return ApiResponse.ok(configService.save(defaults, adminId));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /** 预览某个特殊奖的点亮格（调试展示用）。 */
    @GetMapping("/special-cells")
    public ApiResponse<Map<String, Object>> specialCells(String id) {
        SlotConfig cfg = configService.current();
        Map<String, Object> data = new HashMap<>();
        data.put("id", id);
        data.put("cells", SlotEngine.specialCells(cfg, id));
        return ApiResponse.ok(data);
    }
}
