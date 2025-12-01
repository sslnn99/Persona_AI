package com.example.personaai;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

// 1. 标记为数据库表
@Entity(tableName = "messages")
public class Msg {

    // ✅✅✅ 关键修复：补回这两个常量，报错就会消失
    public static final int TYPE_RECEIVED = 0;
    public static final int TYPE_SENT = 1;

    @PrimaryKey(autoGenerate = true)
    private int id; // 数据库自增ID

    private String content;
    private int type; // 0: 接收, 1: 发送
    private String personaPrompt;

    // 关联到具体的人设ID
    private String personaId;
    private long timestamp;

    // 构造函数
    public Msg(String content, int type, String personaPrompt, String personaId, long timestamp) {
        this.content = content;
        this.type = type;
        this.personaPrompt = personaPrompt;
        this.personaId = personaId;
        this.timestamp = timestamp;
    }

    // --- Getters and Setters ---

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getContent() { return content; }
    public int getType() { return type; }
    public String getPersonaPrompt() { return personaPrompt; }

    public String getPersonaId() { return personaId; }
    public void setPersonaId(String personaId) { this.personaId = personaId; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    // ✅✅✅ 必须加这个方法，否则 ChatActivity 会报错
    public void setContent(String content) {
        this.content = content;
    }
}