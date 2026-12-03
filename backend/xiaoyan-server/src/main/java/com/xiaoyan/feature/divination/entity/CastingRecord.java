package com.xiaoyan.feature.divination.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/** 算一卦历史记录：前端缓存仍是主展示源，本表只做持久化备份。 */
@TableName("divination_record")
public class CastingRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("user_id")
    private Long userId;

    private String question;

    @TableField("cast_json")
    private String castJson;

    @TableField("holds_json")
    private String holdsJson;

    private String ben;

    private String bian;

    @TableField("client_time")
    private String clientTime;

    @TableField("created_at")
    private LocalDateTime createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getQuestion() {
        return question;
    }

    public void setQuestion(String question) {
        this.question = question;
    }

    public String getCastJson() {
        return castJson;
    }

    public void setCastJson(String castJson) {
        this.castJson = castJson;
    }

    public String getHoldsJson() {
        return holdsJson;
    }

    public void setHoldsJson(String holdsJson) {
        this.holdsJson = holdsJson;
    }

    public String getBen() {
        return ben;
    }

    public void setBen(String ben) {
        this.ben = ben;
    }

    public String getBian() {
        return bian;
    }

    public void setBian(String bian) {
        this.bian = bian;
    }

    public String getClientTime() {
        return clientTime;
    }

    public void setClientTime(String clientTime) {
        this.clientTime = clientTime;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
