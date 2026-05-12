package com.example.myfristdemo.model;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * 诗词实体类 - 对应数据库中的 poems 表
 */
@Entity(tableName = "poems")
public class Poem {

    @PrimaryKey(autoGenerate = true)
    private int id;

    @ColumnInfo(name = "title")
    private String title;

    @ColumnInfo(name = "author")
    private String author;

    @ColumnInfo(name = "famous_line")
    private String famousLine;

    @ColumnInfo(name = "original_text")
    private String originalText;

    @ColumnInfo(name = "author_bio")
    private String authorBio;

    @ColumnInfo(name = "annotations")
    private String annotations;

    @ColumnInfo(name = "translation")
    private String translation;

    @ColumnInfo(name = "appreciation")
    private String appreciation;

    @ColumnInfo(name = "cover_res_name")
    private String coverResName;

    @ColumnInfo(name = "is_favorite")
    private boolean isFavorite;

    @ColumnInfo(name = "category")
    private String category;

    // 空构造函数（Room 必需）
    public Poem() {
    }

    // 完整参数构造函数
    public Poem(String title, String author, String famousLine, String originalText,
                String authorBio, String annotations, String translation,
                String appreciation, String coverResName, boolean isFavorite, String category) {
        this.title = title;
        this.author = author;
        this.famousLine = famousLine;
        this.originalText = originalText;
        this.authorBio = authorBio;
        this.annotations = annotations;
        this.translation = translation;
        this.appreciation = appreciation;
        this.coverResName = coverResName;
        this.isFavorite = isFavorite;
        this.category = category;
    }

    // Getter & Setter 方法
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }

    public String getFamousLine() { return famousLine; }
    public void setFamousLine(String famousLine) { this.famousLine = famousLine; }

    public String getOriginalText() { return originalText; }
    public void setOriginalText(String originalText) { this.originalText = originalText; }

    public String getAuthorBio() { return authorBio; }
    public void setAuthorBio(String authorBio) { this.authorBio = authorBio; }

    public String getAnnotations() { return annotations; }
    public void setAnnotations(String annotations) { this.annotations = annotations; }

    public String getTranslation() { return translation; }
    public void setTranslation(String translation) { this.translation = translation; }

    public String getAppreciation() { return appreciation; }
    public void setAppreciation(String appreciation) { this.appreciation = appreciation; }

    public String getCoverResName() { return coverResName; }
    public void setCoverResName(String coverResName) { this.coverResName = coverResName; }

    public boolean isFavorite() { return isFavorite; }
    public void setFavorite(boolean favorite) { isFavorite = favorite; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
}
