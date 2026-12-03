package com.xiaoyan.feature.slot.account.dto;

/** 排行榜原始行：积分账户关联用户后的查询结果。 */
public class LeaderboardRow {

    private Long userId;
    private String name;
    private String email;
    private Integer points;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public Integer getPoints() {
        return points;
    }

    public void setPoints(Integer points) {
        this.points = points;
    }
}
