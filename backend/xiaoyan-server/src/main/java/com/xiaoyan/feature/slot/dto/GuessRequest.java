package com.xiaoyan.feature.slot.dto;

import javax.validation.constraints.Pattern;

/** 比倍猜大小请求。 */
public class GuessRequest {

    @Pattern(regexp = "small|big", message = "guess 只能是 small 或 big")
    private String guess;

    public String getGuess() {
        return guess;
    }

    public void setGuess(String guess) {
        this.guess = guess;
    }
}
