package com.example.myfristdemo.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.example.myfristdemo.model.Novel;

import java.util.List;

/**
 * 小说数据访问对象接口（DAO）
 */
@Dao
public interface NovelDao {

    // 查询所有小说
    @Query("SELECT * FROM novels ORDER BY id ASC")
    LiveData<List<Novel>> getAllNovels();

    // 同步查询所有小说
    @Query("SELECT * FROM novels ORDER BY id ASC")
    List<Novel> loadAllNovelsSync();

    // 根据 ID 查询
    @Query("SELECT * FROM novels WHERE id = :id LIMIT 1")
    Novel findById(int id);

    // 根据分类查询
    @Query("SELECT * FROM novels WHERE category = :category ORDER BY id ASC")
    LiveData<List<Novel>> getByCategory(String category);

    // 获取总数
    @Query("SELECT COUNT(*) FROM novels")
    int getCount();

    // 插入
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(Novel novel);

    // 批量插入
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long[] insertAll(List<Novel> novels);

    // 更新
    @Update
    void update(Novel novel);

    // 删除
    @Delete
    void delete(Novel novel);

    // 清空
    @Query("DELETE FROM novels")
    void deleteAll();
}
