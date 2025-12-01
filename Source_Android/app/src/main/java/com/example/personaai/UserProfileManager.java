package com.example.personaai;

import android.content.Context;
import android.content.SharedPreferences;

public class UserProfileManager {

    private static final String PREF_NAME = "UserProfile";
    private final SharedPreferences prefs;

    public UserProfileManager(Context context) {
        // 获取当前用户 ID
        SessionManager session = new SessionManager(context);
        String userId = session.getCurrentUserId();
        String prefFileName = "UserProfile"; // 默认

        if (userId != null) {
            // ✅ 关键：不同的用户用不同的 Preference 文件
            prefFileName = "UserProfile_" + userId;
        }

        prefs = context.getSharedPreferences(prefFileName, Context.MODE_PRIVATE);
    }

    // 保存我的信息
    public void saveProfile(String name, String description, String avatarUrl) {
        prefs.edit()
                .putString("user_name", name)
                .putString("user_desc", description)
                .putString("user_avatar", avatarUrl)
                .apply();
    }

    // 获取名字 (默认值: 我)
    public String getName() {
        return prefs.getString("user_name", "我 (点击编辑)");
    }

    // 获取简介
    public String getDescription() {
        return prefs.getString("user_desc", "点击此处设置我的专属人设...");
    }

    // 获取头像URL
    public String getAvatarUrl() {
        return prefs.getString("user_avatar", "");
    }
}