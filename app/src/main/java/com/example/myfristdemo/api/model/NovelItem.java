package com.example.myfristdemo.api.model;

/**
 * 小说列表项（小说列表接口返回的每条数据）
 */
public class NovelItem {
    private int id;
    private String title;
    private String author;
    private String category;
    private String description;
    private String cover_url;
    private int word_count;
    private int chapter_count;
    private String status;
    private String created_at;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getCover_url() { return cover_url; }
    public void setCover_url(String cover_url) { this.cover_url = cover_url; }
    public int getWord_count() { return word_count; }
    public void setWord_count(int word_count) { this.word_count = word_count; }
    public int getChapter_count() { return chapter_count; }
    public void setChapter_count(int chapter_count) { this.chapter_count = chapter_count; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getCreated_at() { return created_at; }
    public void setCreated_at(String created_at) { this.created_at = created_at; }
}
