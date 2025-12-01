package com.example.personaai;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "posts")
public class Post {
    @PrimaryKey
    @NonNull
    private String postId;

    private String personaId;
    private String personaName;
    private String personaAvatarUrl;
    private String content;

    // ✅ 新增：图片的 URL (如果没有图则为空字符串)
    private String imageUrl;

    private long timestamp;

    // ✅ 更新构造函数，加入 imageUrl
    public Post(@NonNull String postId, String personaId, String personaName, String personaAvatarUrl, String content, String imageUrl, long timestamp) {
        this.postId = postId;
        this.personaId = personaId;
        this.personaName = personaName;
        this.personaAvatarUrl = personaAvatarUrl;
        this.content = content;
        this.imageUrl = imageUrl;
        this.timestamp = timestamp;
    }

    // Getters
    @NonNull public String getPostId() { return postId; }
    public String getPersonaId() { return personaId; }
    public String getPersonaName() { return personaName; }
    public String getPersonaAvatarUrl() { return personaAvatarUrl; }
    public String getContent() { return content; }

    // ✅ 新增 Getter
    public String getImageUrl() { return imageUrl; }

    public long getTimestamp() { return timestamp; }
}