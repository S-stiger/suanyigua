package com.xiaoyan.feature.slot.points.dto;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

/** 管理员生成积分兑换码请求。 */
public class CreateCodeRequest {

    @NotNull(message = "请填写积分")
    @Min(value = 1, message = "积分至少为 1")
    @Max(value = 100000, message = "单个兑换码最多 100000 积分")
    private Integer points;

    public Integer getPoints() {
        return points;
    }

    public void setPoints(Integer points) {
        this.points = points;
    }
}
