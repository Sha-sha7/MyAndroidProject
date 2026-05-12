package com.example.myfristdemo.api.model;

/**
 * 用户信息（用于 GET /api/auth/me 和收藏列表中的小说作者等）
 */
public class UserInfo {
    private int id;
    private String username;
    private String nickname;
    private String avatar;
    private String email;
    private String created_at;

    // 收藏列表中小说字段
    private String title;
    private String author;
    private String category;
    private String cover_url;
    private int word_count;
    private String status;
    private String favorited_at;

    // Getter & Setter
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }
    public String getAvatar() { return avatar; }
    public void setAvatar(String avatar) { this.avatar = avatar; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getCreated_at() { return created_at; }
    public void setCreated_at(String created_at) { this.created_at = created_at; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getCover_url() { return cover_url; }
    public void setCover_url(String cover_url) { this.cover_url = cover_url; }
    public int getWord_count() { return word_count; }
    public void setWord_count(int word_count) { this.word_count = word_count; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getFavorited_at() { return favorited_at; }
    public void setFavorited_at(String favorited_at) { this.favorited_at = favorited_at; }
}
