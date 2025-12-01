package com.example.personaai;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {
    private static final String PREF_NAME = "AppSession";
    private static final String KEY_CURRENT_USER = "current_user_id";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    // 登录：保存用户名作为 ID
    public void login(String username) {
        prefs.edit().putString(KEY_CURRENT_USER, username).apply();
    }

    // 获取当前用户 ID (如果是空，说明没登录)
    public String getCurrentUserId() {
        return prefs.getString(KEY_CURRENT_USER, null);
    }

    // 登出
    public void logout() {
        prefs.edit().remove(KEY_CURRENT_USER).apply();
    }

    // 判断是否已登录
    public boolean isLoggedIn() {
        return getCurrentUserId() != null;
    }
}