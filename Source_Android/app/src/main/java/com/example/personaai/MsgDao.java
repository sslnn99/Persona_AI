package com.example.personaai;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import java.util.List;

@Dao
public interface MsgDao {
    @Insert
    void insert(Msg msg);

    // 根据 personaId 查询对应的聊天记录
    @Query("SELECT * FROM messages WHERE personaId = :personaId ORDER BY timestamp ASC")
    List<Msg> getMessagesByPersona(String personaId);

    @Query("SELECT * FROM messages WHERE personaId = :personaId AND content LIKE '%' || :keyword || '%' ORDER BY timestamp ASC")
    List<Msg> searchMessages(String personaId, String keyword);
}