package com.example.myfristdemo.api.model;

/**
 * 章节内容响应的 data 部分
 * 包含完整章节正文 + 上一章/下一章信息
 */
public class ChapterContentData {
    private int id;
    private int novel_id;
    private int chapter_order;
    private String title;
    private String content;
    private int word_count;
    private ChapterRef prevChapter;
    private ChapterRef nextChapter;

    /**
     * 相邻章节引用（仅含 id + title，不含正文）
     */
    public static class ChapterRef {
        private int id;
        private String title;

        public int getId() { return id; }
        public String getTitle() { return title; }
    }

    public int getId() { return id; }
    public int getNovel_id() { return novel_id; }
    public int getChapter_order() { return chapter_order; }
    public String getTitle() { return title; }
    public String getContent() { return content; }
    public int getWord_count() { return word_count; }
    public ChapterRef getPrevChapter() { return prevChapter; }
    public ChapterRef getNextChapter() { return nextChapter; }
}
