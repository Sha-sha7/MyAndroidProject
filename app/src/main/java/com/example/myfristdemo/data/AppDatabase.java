package com.example.myfristdemo.data;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.example.myfristdemo.model.Chapter;
import com.example.myfristdemo.model.Novel;
import com.example.myfristdemo.model.Poem;
import com.example.myfristdemo.model.QuizRecord;
import com.example.myfristdemo.model.User;

/**
 * Room 数据库定义
 * 单例模式，全局唯一实例
 */
@Database(entities = {Poem.class, User.class, Novel.class, Chapter.class, QuizRecord.class}, version = 6, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    private static volatile AppDatabase INSTANCE;

    /**
     * 获取数据库实例（单例）
     */
    public static synchronized AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            INSTANCE = Room.databaseBuilder(
                            context.getApplicationContext(),
                            AppDatabase.class,
                            "poetry_app.db"
                    )
                    .allowMainThreadQueries()  // 允许主线程查询（简化操作）
                    .fallbackToDestructiveMigration()
                    .build();
        }
        return INSTANCE;
    }

    /**
     * 获取 DAO 对象
     */
    public abstract PoemDao poemDao();

    public abstract UserDao userDao();

    public abstract NovelDao novelDao();

    public abstract ChapterDao chapterDao();

    public abstract QuizRecordDao quizRecordDao();
}
