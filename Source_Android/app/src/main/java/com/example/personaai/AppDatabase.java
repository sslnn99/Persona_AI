package com.example.personaai;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(entities = {Persona.class, Post.class, Msg.class}, version = 5, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    public abstract PersonaDao personaDao();
    public abstract PostDao postDao();
    public abstract MsgDao msgDao();

    private static volatile AppDatabase INSTANCE;

    public static AppDatabase getDatabase(final Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    SessionManager session = new SessionManager(context);
                    String userId = session.getCurrentUserId();

                    String dbName = "persona_database_default";
                    if (userId != null) {
                        // ✅✅✅ 特殊处理：如果用户名叫 "old"，就强行连回旧数据库
                        if (userId.equals("admin")) {
                            dbName = "persona_database"; // 这是你之前单机版的文件名
                        } else {
                            dbName = "persona_database_" + userId;
                        }
                    }

                    INSTANCE = Room.databaseBuilder(context.getApplicationContext(),
                                    AppDatabase.class, dbName)
                            .fallbackToDestructiveMigration()
                            .build();
                }
            }
        }
        return INSTANCE;
    }

    // ✅ 新增：切换用户时，必须销毁旧实例，否则会一直连着旧数据库
    public static void logout(Context context) {
        if (INSTANCE != null && INSTANCE.isOpen()) {
            INSTANCE.close();
        }
        INSTANCE = null;

        // 同时清除个人资料缓存（如果有的话）
        // 这里只是重置数据库连接
    }
}