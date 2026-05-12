package com.example.myfristdemo.model;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * 小说实体类 - 对应数据库中的 novels 表
 */
@Entity(tableName = "novels")
public class Novel {

    @PrimaryKey(autoGenerate = true)
    private int id;

    @ColumnInfo(name = "title")
    private String title;

    @ColumnInfo(name = "author")
    private String author;

    @ColumnInfo(name = "cover_res_name")
    private String coverResName;

    @ColumnInfo(name = "category")
    private String category;

    @ColumnInfo(name = "description")
    private String description;

    @ColumnInfo(name = "word_count")
    private int wordCount;

    @ColumnInfo(name = "chapter_count")
    private int chapterCount;

    @ColumnInfo(name = "status")
    private String status; // 连载中 / 已完结

    public Novel() {
    }

    public Novel(String title, String author, String coverResName, String category,
                 String description, int wordCount, int chapterCount, String status) {
        this.title = title;
        this.author = author;
        this.coverResName = coverResName;
        this.category = category;
        this.description = description;
        this.wordCount = wordCount;
        this.chapterCount = chapterCount;
        this.status = status;
    }

    // Getter & Setter
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }

    public String getCoverResName() { return coverResName; }
    public void setCoverResName(String coverResName) { this.coverResName = coverResName; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public int getWordCount() { return wordCount; }
    public void setWordCount(int wordCount) { this.wordCount = wordCount; }

    public int getChapterCount() { return chapterCount; }
    public void setChapterCount(int chapterCount) { this.chapterCount = chapterCount; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
