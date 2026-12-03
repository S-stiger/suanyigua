package com.xiaoyan.feature.slot.points.dto;

import javax.validation.constraints.NotBlank;

/** 普通用户兑换积分兑换码请求。 */
public class RedeemRequest {

    @NotBlank(message = "请输入兑换码")
    private String code;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }
}
