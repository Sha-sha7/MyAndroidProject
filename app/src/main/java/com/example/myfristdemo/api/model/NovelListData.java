package com.example.myfristdemo.api.model;

import java.util.List;
import java.util.Map;

/**
 * 小说列表响应的 data 部分
 * 包含 list 数组和 pagination 分页信息
 */
public class NovelListData {
    private List<NovelItem> list;
    private Pagination pagination;

    public static class Pagination {
        private int page;
        private int limit;
        private int total;

        public int getPage() { return page; }
        public int getLimit() { return limit; }
        public int getTotal() { return total; }
    }

    public List<NovelItem> getList() { return list; }
    public Pagination getPagination() { return pagination; }
}
