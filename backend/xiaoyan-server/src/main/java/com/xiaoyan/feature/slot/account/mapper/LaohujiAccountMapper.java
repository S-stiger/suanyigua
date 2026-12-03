package com.xiaoyan.feature.slot.account.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiaoyan.feature.slot.account.dto.LeaderboardRow;
import com.xiaoyan.feature.slot.account.entity.LaohujiAccount;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface LaohujiAccountMapper extends BaseMapper<LaohujiAccount> {

    /** 积分排行榜：按积分降序，同分按最近更新靠前的排前面。 */
    @Select("SELECT u.id AS userId, u.name AS name, u.email AS email, l.points AS points "
            + "FROM laohuji l JOIN `user` u ON u.id = l.user_id "
            + "ORDER BY l.points DESC, l.updated_at ASC")
    List<LeaderboardRow> leaderboard();
}
