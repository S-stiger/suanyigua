package com.xiaoyan.feature.divination.dto;

import java.util.List;

public class RecordVO {

    private final Long id;
    private final String question;
    private final List<Integer> cast;
    private final String ben;
    private final String bian;
    private final String clientTime;
    private final String createdAt;

    public RecordVO(Long id, String question, List<Integer> cast, String ben, String bian,
                    String clientTime, String createdAt) {
        this.id = id;
        this.question = question;
        this.cast = cast;
        this.ben = ben;
        this.bian = bian;
        this.clientTime = clientTime;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getQuestion() {
        return question;
    }

    public List<Integer> getCast() {
        return cast;
    }

    public String getBen() {
        return ben;
    }

    public String getBian() {
        return bian;
    }

    public String getClientTime() {
        return clientTime;
    }

    public String getCreatedAt() {
        return createdAt;
    }
}
