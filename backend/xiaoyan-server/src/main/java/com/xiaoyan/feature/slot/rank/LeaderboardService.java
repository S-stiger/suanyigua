package com.xiaoyan.feature.slot.rank;

import com.xiaoyan.feature.auth.AuthContext;
import com.xiaoyan.feature.slot.account.dto.LeaderboardRow;
import com.xiaoyan.feature.slot.account.mapper.LaohujiAccountMapper;
import com.xiaoyan.feature.slot.rank.dto.LeaderboardVO;
import org.springframework.stereotype.Service;

import java.util.List;

/** 积分排行榜：数据源以 laohuji 账户为准，名称来自 user 表。 */
@Service
public class LeaderboardService {

    /** 榜单展示前 20 名；自己的名次无论是否上榜都会返回。 */
    private static final int TOP_N = 20;

    private final LaohujiAccountMapper accountMapper;

    public LeaderboardService(LaohujiAccountMapper accountMapper) {
        this.accountMapper = accountMapper;
    }

    public LeaderboardVO leaderboard() {
        List<LeaderboardRow> rows = accountMapper.leaderboard();
        LeaderboardVO vo = new LeaderboardVO();
        Long currentUserId = AuthContext.currentUserId();
        for (int i = 0; i < rows.size(); i++) {
            LeaderboardRow row = rows.get(i);
            LeaderboardVO.Item item = new LeaderboardVO.Item(
                    i + 1, displayName(row), row.getPoints() == null ? 0 : row.getPoints());
            if (i < TOP_N) {
                vo.getList().add(item);
            }
            if (currentUserId != null && currentUserId.equals(row.getUserId())) {
                vo.setMe(item);
            }
        }
        return vo;
    }

    /** 有名称用名称，老账号没有名称时回退为脱敏邮箱，不暴露完整邮箱。 */
    private static String displayName(LeaderboardRow row) {
        if (row.getName() != null && !row.getName().trim().isEmpty()) {
            return row.getName().trim();
        }
        String email = row.getEmail() == null ? "" : row.getEmail().trim();
        int at = email.indexOf('@');
        if (at <= 0) {
            return "用户" + row.getUserId();
        }
        return email.substring(0, 1) + "***" + email.substring(at);
    }
}
