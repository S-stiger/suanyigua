package com.xiaoyan.feature.slot.rank;

import com.xiaoyan.common.ApiResponse;
import com.xiaoyan.feature.slot.rank.dto.LeaderboardVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 积分排行榜：所有登录用户可读，无管理员限制。 */
@RestController
@RequestMapping("/api/laohuji")
public class LeaderboardController {

    private final LeaderboardService leaderboardService;

    public LeaderboardController(LeaderboardService leaderboardService) {
        this.leaderboardService = leaderboardService;
    }

    @GetMapping("/leaderboard")
    public ApiResponse<LeaderboardVO> leaderboard() {
        return ApiResponse.ok(leaderboardService.leaderboard());
    }
}
