package com.xiaoyan.feature.divination;

import com.xiaoyan.feature.auth.AuthContext;
import com.xiaoyan.common.ApiResponse;
import com.xiaoyan.feature.divination.dto.RecordRequest;
import com.xiaoyan.feature.divination.dto.RecordVO;
import com.xiaoyan.feature.divination.service.CastingRecordService;
import com.xiaoyan.feature.slot.SlotMachineService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/divination")
public class CastingRecordController {

    private final CastingRecordService service;
    private final SlotMachineService slotMachineService;

    public CastingRecordController(CastingRecordService service, SlotMachineService slotMachineService) {
        this.service = service;
        this.slotMachineService = slotMachineService;
    }

    /** 起卦前扣 1 积分；积分账户按 user_id 与用户绑定。 */
    @PostMapping("/consume")
    public ApiResponse<Map<String, Object>> consume() {
        Map<String, Object> data = new HashMap<>();
        data.put("points", slotMachineService.consumeForDivination(AuthContext.currentUserId()));
        return ApiResponse.ok(data);
    }

    /** 静默上报：失败不影响前端缓存与当前流程。 */
    @PostMapping("/records")
    public ApiResponse<Long> save(@Valid @RequestBody RecordRequest request) {
        return ApiResponse.ok(service.save(AuthContext.currentUserId(), request));
    }

    @GetMapping("/records")
    public ApiResponse<List<RecordVO>> list(@RequestParam(defaultValue = "100") int limit) {
        return ApiResponse.ok(service.list(AuthContext.currentUserId(), limit));
    }
}
