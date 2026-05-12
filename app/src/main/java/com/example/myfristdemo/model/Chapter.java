package com.example.myfristdemo.model;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * 章节实体类 - 对应数据库中的 chapters 表
 */
@Entity(
        tableName = "chapters",
        foreignKeys = @ForeignKey(
                entity = Novel.class,
                parentColumns = "id",
                childColumns = "novel_id",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {@Index("novel_id")}
)
public class Chapter {

    @PrimaryKey(autoGenerate = true)
    private int id;

    @ColumnInfo(name = "novel_id")
    private int novelId;

    @ColumnInfo(name = "chapter_order")
    private int chapterOrder;

    @ColumnInfo(name = "title")
    private String title;

    @ColumnInfo(name = "content")
    private String content;

    public Chapter() {
    }

    public Chapter(int novelId, int chapterOrder, String title, String content) {
        this.novelId = novelId;
        this.chapterOrder = chapterOrder;
        this.title = title;
        this.content = content;
    }

    // Getter & Setter
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getNovelId() { return novelId; }
    public void setNovelId(int novelId) { this.novelId = novelId; }

    public int getChapterOrder() { return chapterOrder; }
    public void setChapterOrder(int chapterOrder) { this.chapterOrder = chapterOrder; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
}
