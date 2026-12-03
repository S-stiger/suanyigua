package com.xiaoyan.feature.slot.dto;

import javax.validation.constraints.NotNull;
import java.util.Map;

/** 押注跑灯请求：clientId 幂等键 + 各门押分。 */
public class SpinRequest {

    @NotNull(message = "clientId 不能为空")
    private String clientId;

    @NotNull(message = "bets 不能为空")
    private Map<String, Integer> bets;

    public String getClientId() {
        return clientId;
    }

    public void setClientId(String clientId) {
        this.clientId = clientId;
    }

    public Map<String, Integer> getBets() {
        return bets;
    }

    public void setBets(Map<String, Integer> bets) {
        this.bets = bets;
    }
}
