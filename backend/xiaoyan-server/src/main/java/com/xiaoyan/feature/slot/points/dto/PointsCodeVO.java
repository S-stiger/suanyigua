package com.xiaoyan.feature.slot.points.dto;

import com.xiaoyan.feature.slot.points.entity.PointsCode;

import java.time.format.DateTimeFormatter;

/** 管理端展示用兑换码视图，日期统一为字符串，避免前端解析 LocalDateTime 差异。 */
public class PointsCodeVO {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final Long id;
    private final String code;
    private final int points;
    private final boolean used;
    private final Long usedBy;
    private final String usedAt;
    private final String createdAt;

    public PointsCodeVO(PointsCode entity) {
        this.id = entity.getId();
        this.code = entity.getCode();
        this.points = entity.getPoints() == null ? 0 : entity.getPoints();
        this.used = entity.getUsedBy() != null;
        this.usedBy = entity.getUsedBy();
        this.usedAt = entity.getUsedAt() == null ? null : entity.getUsedAt().format(FMT);
        this.createdAt = entity.getCreatedAt() == null ? null : entity.getCreatedAt().format(FMT);
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public int getPoints() { return points; }
    public boolean isUsed() { return used; }
    public Long getUsedBy() { return usedBy; }
    public String getUsedAt() { return usedAt; }
    public String getCreatedAt() { return createdAt; }
}
