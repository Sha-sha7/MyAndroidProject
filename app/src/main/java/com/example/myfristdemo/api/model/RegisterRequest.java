package com.example.myfristdemo.api.model;

/**
 * 注册请求体（含邮箱验证码）
 * 对应 POST /api/auth/register
 */
public class RegisterRequest {
    private String username;
    private String password;
    private String email;
    private String verificationCode;

    public RegisterRequest(String username, String password, String email, String verificationCode) {
        this.username = username;
        this.password = password;
        this.email = email;
        this.verificationCode = verificationCode;
    }
}
