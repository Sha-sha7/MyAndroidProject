package com.example.myfristdemo.api.model;

import com.google.gson.annotations.SerializedName;

/**
 * 发表评论请求体
 */
public class CommentRequest {
    private String poem_title;
    private String content;

    public CommentRequest() {}

    public CommentRequest(String poemTitle, String content) {
        this.poem_title = poemTitle;
        this.content = content;
    }

    public String getPoem_title() { return poem_title; }
    public void setPoem_title(String poemTitle) { this.poem_title = poemTitle; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
}
