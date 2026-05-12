package com.example.myfristdemo.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.example.myfristdemo.model.Poem;

import java.util.List;

/**
 * 诗词数据访问对象接口（DAO）
 * Room 会自动生成此接口的实现类
 */
@Dao
public interface PoemDao {

    // 查询所有诗词，按 ID 排列（异步观察）
    @Query("SELECT * FROM poems ORDER BY id ASC")
    LiveData<List<Poem>> getAllPoems();

    // 查询所有诗词（同步，主线程可用）
    @Query("SELECT * FROM poems ORDER BY id ASC")
    List<Poem> loadAllPoemsSync();

    // 查询所有收藏的诗词
    @Query("SELECT * FROM poems WHERE is_favorite = 1 ORDER BY id ASC")
    LiveData<List<Poem>> getFavoritePoems();

    // 根据标题查询单首诗词
    @Query("SELECT * FROM poems WHERE title = :title LIMIT 1")
    Poem findByTitle(String title);

    // 根据 ID 查询
    @Query("SELECT * FROM poems WHERE id = :id LIMIT 1")
    Poem findById(int id);

    // 获取诗词总数
    @Query("SELECT COUNT(*) FROM poems")
    int getCount();

    // 插入单首诗词（冲突时替换）
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(Poem poem);

    // 批量插入
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long[] insertAll(List<Poem> poems);

    // 更新诗词
    @Update
    void update(Poem poem);

    // 删除诗词
    @Delete
    void delete(Poem poem);

    // 清空所有数据
    @Query("DELETE FROM poems")
    void deleteAll();
}
