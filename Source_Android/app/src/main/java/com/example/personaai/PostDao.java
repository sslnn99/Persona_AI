package com.example.personaai;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface PostDao {
    // 插入新帖子
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(Post post);

    // 获取所有帖子，按时间倒序（最新的在最上面）
    @Query("SELECT * FROM posts ORDER BY timestamp DESC")
    List<Post> getAllPosts();

    // 根据 Persona ID 获取帖子（可选功能）
    @Query("SELECT * FROM posts WHERE personaId = :personaId ORDER BY timestamp DESC")
    List<Post> getPostsByPersona(String personaId);

    // ✅✅✅ 新增：删除单个帖子
    @Delete
    void delete(Post post);
}