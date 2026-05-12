package com.example.myfristdemo.api.model;

/**
 * 登录/注册 响应的 data 部分
 * 包含 token 和用户基本信息
 */
public class LoginResponse {
    private String token;
    private User user;

    public static class User {
        private int id;
        private String username;
        private String nickname;
        private String avatar;

        public int getId() { return id; }
        public String getUsername() { return username; }
        public String getNickname() { return nickname; }
        public String getAvatar() { return avatar; }
    }

    public String getToken() { return token; }
    public User getUser() { return user; }
}
