package com.xiaoyan.feature.slot.account;

import com.xiaoyan.feature.auth.AuthContext;
import com.xiaoyan.common.ApiResponse;
import com.xiaoyan.feature.slot.SlotMachineService;
import com.xiaoyan.feature.slot.dto.GuessRequest;
import com.xiaoyan.feature.slot.dto.SpinRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.Map;

/** 老虎机游戏接口：账户、跑灯、比倍、落袋、救济金。 */
@RestController
@RequestMapping("/api/laohuji")
public class LaohujiController {

    private final SlotMachineService game;

    public LaohujiController(SlotMachineService game) {
        this.game = game;
    }

    @GetMapping("/account")
    public ApiResponse<Map<String, Object>> account() {
        return ApiResponse.ok(game.account(AuthContext.currentUserId()));
    }

    @PostMapping("/spin")
    public ApiResponse<Map<String, Object>> spin(@Valid @RequestBody SpinRequest request) {
        return ApiResponse.ok(game.spin(AuthContext.currentUserId(),
                request.getClientId(), request.getBets()));
    }

    @PostMapping("/double")
    public ApiResponse<Map<String, Object>> playDouble(@Valid @RequestBody GuessRequest request) {
        return ApiResponse.ok(game.playDouble(AuthContext.currentUserId(), request.getGuess()));
    }

    @PostMapping("/cashout")
    public ApiResponse<Map<String, Object>> cashout() {
        return ApiResponse.ok(game.cashout(AuthContext.currentUserId()));
    }

    @PostMapping("/relief")
    public ApiResponse<Map<String, Object>> relief() {
        return ApiResponse.ok(game.relief(AuthContext.currentUserId()));
    }

    @GetMapping("/balance")
    public ApiResponse<Map<String, Object>> balance() {
        return ApiResponse.ok(game.balance(AuthContext.currentUserId()));
    }
}
