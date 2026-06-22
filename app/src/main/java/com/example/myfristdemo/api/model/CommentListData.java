package com.example.myfristdemo.api.model;

import java.util.List;

import com.google.gson.annotations.SerializedName;

/**
 * 评论列表响应数据
 */
public class CommentListData {
    @SerializedName("list")
    private List<CommentItem> list;

    private int total;
    private int page;
    private int limit;

    public List<CommentItem> getList() { return list; }
    public void setList(List<CommentItem> list) { this.list = list; }

    public int getTotal() { return total; }
    public void setTotal(int total) { this.total = total; }

    public int getPage() { return page; }
    public void setPage(int page) { this.page = page; }

    public int getLimit() { return limit; }
    public void setLimit(int limit) { this.limit = limit; }
}
