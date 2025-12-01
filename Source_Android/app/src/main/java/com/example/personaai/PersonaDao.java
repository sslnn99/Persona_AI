package com.example.personaai;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface PersonaDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(Persona persona);

    @Update
    void update(Persona persona);

    @Delete
    void delete(Persona persona);

    @Query("SELECT * FROM personas ORDER BY name ASC")
    List<Persona> getAllPersonas();

    @Query("SELECT * FROM personas WHERE id = :personaId")
    Persona getPersonaById(String personaId);

    @Query("SELECT * FROM personas WHERE isFollowed = 1 ORDER BY name ASC")
    List<Persona> getFollowedPersonas();

    // ✅✅✅ 新增：根据名字模糊搜索 (不区分大小写)
    // LIKE '%' || :keyword || '%' 表示只要名字里包含这个词就算匹配
    @Query("SELECT * FROM personas WHERE name LIKE '%' || :keyword || '%' ORDER BY name ASC")
    List<Persona> searchPersonasByName(String keyword);

    // 查我关注/聊过的角色 (用于生成用户画像)
    @Query("SELECT * FROM personas WHERE isFollowed = 1")
    List<Persona> getInteractedPersonas();

    // 查我没关注的角色 (作为候选池)
    @Query("SELECT * FROM personas WHERE isFollowed = 0")
    List<Persona> getCandidatePersonas();
}