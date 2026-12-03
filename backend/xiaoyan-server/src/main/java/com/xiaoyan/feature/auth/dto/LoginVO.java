package com.xiaoyan.feature.auth.dto;

public class LoginVO {

    private final String token;
    private final String email;
    private final String name;
    private final String role;

    public LoginVO(String token, String email, String name, String role) {
        this.token = token;
        this.email = email;
        this.name = name;
        this.role = role;
    }

    public String getToken() {
        return token;
    }

    public String getEmail() {
        return email;
    }

    public String getName() {
        return name;
    }

    public String getRole() {
        return role;
    }
}
