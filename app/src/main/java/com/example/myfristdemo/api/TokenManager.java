package com.example.myfristdemo.api;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * JWT Token 管理工具类
 * 负责 Token 的持久化存储与读取
 */
public class TokenManager {

    private static final String PREFS_NAME = "auth_prefs";
    private static final String KEY_TOKEN = "jwt_token";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_USER_ID = "user_id";

    private static SharedPreferences prefs;

    /**
     * 初始化（建议在 Application.onCreate() 中调用一次）
     */
    public static void init(Context context) {
        if (prefs == null) {
            prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        }
    }

    /**
     * 保存 Token 和用户基本信息
     */
    public static void saveToken(String token, String username, int userId) {
        if (prefs == null) return;
        prefs.edit()
                .putString(KEY_TOKEN, token)
                .putString(KEY_USERNAME, username)
                .putInt(KEY_USER_ID, userId)
                .apply();
    }

    /**
     * 获取当前 Token
     */
    public static String getToken() {
        if (prefs == null) return null;
        return prefs.getString(KEY_TOKEN, null);
    }

    /**
     * 获取当前登录的用户名
     */
    public static String getUsername() {
        if (prefs == null) return null;
        return prefs.getString(KEY_USERNAME, null);
    }

    /**
     * 获取当前用户ID
     */
    public static int getUserId() {
        if (prefs == null) return -1;
        return prefs.getInt(KEY_USER_ID, -1);
    }

    /**
     * 检查是否已登录
     */
    public static boolean isLoggedIn() {
        return getToken() != null && !getToken().isEmpty();
    }

    /**
     * 清除 Token（退出登录时调用）
     */
    public static void clearToken() {
        if (prefs == null) return;
        prefs.edit()
                .remove(KEY_TOKEN)
                .remove(KEY_USERNAME)
                .remove(KEY_USER_ID)
                .apply();
    }
}
