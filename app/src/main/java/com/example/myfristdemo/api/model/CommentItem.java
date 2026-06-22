package com.example.myfristdemo.api.model;

import com.google.gson.annotations.SerializedName;

/**
 * 单条评论数据
 */
public class CommentItem {
    private int id;
    private CommentUser user;
    private String content;
    private int like_count;
    private boolean is_liked;
    private String created_at;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public CommentUser getUser() { return user; }
    public void setUser(CommentUser user) { this.user = user; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public int getLikeCount() { return like_count; }
    public void setLikeCount(int count) { this.like_count = count; }

    public boolean isLiked() { return is_liked; }
    public void setLiked(boolean liked) { this.is_liked = liked; }

    public String getCreatedAt() { return created_at; }
    public void setCreatedAt(String createdAt) { this.created_at = createdAt; }
}
