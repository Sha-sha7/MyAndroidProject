package com.example.myfristdemo.api.model;

/**
 * 登录请求体
 * 对应 POST /api/auth/login 的请求参数
 */
public class LoginRequest {
    private String username;
    private String password;

    public LoginRequest(String username, String password) {
        this.username = username;
        this.password = password;
    }

    public String getUsername() { return username; }
    public String getPassword() { return password; }
}
