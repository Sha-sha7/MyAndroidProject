package com.example.myfristdemo.api.model;

/**
 * 收藏/取消收藏操作的结果
 * favorited=true 表示已收藏，false 表示已取消
 */
public class FavoriteToggleData {
    private boolean favorited;

    public boolean isFavorited() { return favorited; }
}
