package com.example.myfristdemo.api.model;

import com.google.gson.annotations.SerializedName;

/**
 * 评论用户信息
 */
public class CommentUser {
    private int id;
    private String username;
    private String nickname;
    private String avatar;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }

    public String getAvatar() { return avatar; }
    public void setAvatar(String avatar) { this.avatar = avatar; }

    /** 获取显示名（优先昵称） */
    public String getDisplayName() {
        return (nickname != null && !nickname.isEmpty()) ? nickname : username;
    }
}
