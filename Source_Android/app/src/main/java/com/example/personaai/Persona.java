package com.example.personaai;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

import java.io.Serializable;

@Entity(tableName = "personas")
public class Persona implements Serializable {

    @PrimaryKey
    @NonNull
    private String id;

    private String name;
    private String description;
    private String prompt;
    private String avatarUrl;

    // ✅ 新增：关注状态
    private boolean isFollowed;

    // ✅ 修改构造函数，增加 isFollowed
    public Persona(@NonNull String id, String name, String description, String prompt, String avatarUrl, boolean isFollowed) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.prompt = prompt;
        this.avatarUrl = avatarUrl;
        this.isFollowed = isFollowed;
    }

    // --- Getters and Setters ---

    @NonNull
    public String getId() { return id; }
    public void setId(@NonNull String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getPrompt() { return prompt; }
    public void setPrompt(String prompt) { this.prompt = prompt; }

    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }

    // ✅ 新增 Getter/Setter
    public boolean isFollowed() { return isFollowed; }
    public void setFollowed(boolean followed) { isFollowed = followed; }
}