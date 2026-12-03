package com.xiaoyan.feature.auth.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/** 用户表：邮箱即账号，密码字段为后续登录方式预留。 */
@TableName("user")
public class SysUser {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String email;

    /** 用户名称：注册时填写，排行榜展示；老账号可为 NULL */
    private String name;

    private String ip;

    private String password;

    /** 1 启用，0 停用 */
    private Integer enabled;

    /** USER 普通用户，ADMIN 管理员 */
    private String role;

    @TableField("last_login_at")
    private LocalDateTime lastLoginAt;

    /** 当前有效 token；数据库持久化，项目重启后可恢复登录态 */
    private String token;

    @TableField("token_expire_at")
    private LocalDateTime tokenExpireAt;

    @TableField("created_at")
    private LocalDateTime createdAt;

    @TableField("updated_at")
    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getIp() {
        return ip;
    }

    public void setIp(String ip) {
        this.ip = ip;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public Integer getEnabled() {
        return enabled;
    }

    public void setEnabled(Integer enabled) {
        this.enabled = enabled;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public LocalDateTime getLastLoginAt() {
        return lastLoginAt;
    }

    public void setLastLoginAt(LocalDateTime lastLoginAt) {
        this.lastLoginAt = lastLoginAt;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public LocalDateTime getTokenExpireAt() {
        return tokenExpireAt;
    }

    public void setTokenExpireAt(LocalDateTime tokenExpireAt) {
        this.tokenExpireAt = tokenExpireAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
