package com.example.myfristdemo.api.model;

/**
 * 发送邮箱验证码请求体
 * 对应 POST /api/auth/send-email-code
 */
public class SendCodeRequest {
    private String email;

    public SendCodeRequest(String email) {
        this.email = email;
    }
}
