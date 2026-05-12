package com.example.myfristdemo.api.model;

import java.util.List;

/**
 * 小说详情响应的 data 部分
 * 包含小说完整信息 + 章节列表 + 收藏状态 + 阅读进度
 */
public class NovelDetailData extends NovelItem {
    private List<ChapterSummary> chapters;
    private boolean isFavorited;
    private Integer lastReadChapterId;

    /**
     * 章节摘要（不含正文内容，用于目录展示）
     */
    public static class ChapterSummary {
        private int id;
        private int chapter_order;
        private String title;
        private int word_count;

        public int getId() { return id; }
        public int getChapter_order() { return chapter_order; }
        public String getTitle() { return title; }
        public int getWord_count() { return word_count; }
    }

    public List<ChapterSummary> getChapters() { return chapters; }
    public boolean isFavorited() { return isFavorited; }
    public Integer getLastReadChapterId() { return lastReadChapterId; }
}
