package com.example.myfristdemo.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.example.myfristdemo.model.Chapter;

import java.util.List;

/**
 * 章节数据访问对象接口（DAO）
 */
@Dao
public interface ChapterDao {

    // 根据小说ID查询所有章节（按顺序排列）
    @Query("SELECT * FROM chapters WHERE novel_id = :novelId ORDER BY chapter_order ASC")
    LiveData<List<Chapter>> getChaptersByNovel(int novelId);

    // 同步查询
    @Query("SELECT * FROM chapters WHERE novel_id = :novelId ORDER BY chapter_order ASC")
    List<Chapter> loadChaptersByNovelSync(int novelId);

    // 根据章节 ID 查询
    @Query("SELECT * FROM chapters WHERE id = :chapterId LIMIT 1")
    Chapter findById(int chapterId);

    // 查询某小说的章节数量
    @Query("SELECT COUNT(*) FROM chapters WHERE novel_id = :novelId")
    int getCountByNovel(int novelId);

    // 插入单章节
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(Chapter chapter);

    // 批量插入
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long[] insertAll(List<Chapter> chapters);

    // 清除某小说的所有章节
    @Query("DELETE FROM chapters WHERE novel_id = :novelId")
    void deleteByNovel(int novelId);
}
