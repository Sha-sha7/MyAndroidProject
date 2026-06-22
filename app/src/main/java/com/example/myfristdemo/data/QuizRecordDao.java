package com.example.myfristdemo.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.example.myfristdemo.model.QuizRecord;

import java.util.List;

/**
 * 答题记录 DAO - 支持答题统计 & 错题本
 */
@Dao
public interface QuizRecordDao {

    // ====== 基础 CRUD ======

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(QuizRecord record);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long[] insertAll(List<QuizRecord> records);

    @Update
    void update(QuizRecord record);

    @Delete
    void delete(QuizRecord record);

    // ====== 按模块查询 ======

    /** 查询某模块的所有记录 */
    @Query("SELECT * FROM quiz_records WHERE mode_id = :modeId ORDER BY id DESC")
    List<QuizRecord> getByMode(String modeId);

    /** 查询某模块的答题数量 */
    @Query("SELECT COUNT(*) FROM quiz_records WHERE mode_id = :modeId")
    int getCountByMode(String modeId);

    /** 查询某模块答对的数量 */
    @Query("SELECT COUNT(*) FROM quiz_records WHERE mode_id = :modeId AND is_correct = 1")
    int getCorrectCountByMode(String modeId);

    // ====== 错题本 ======

    /** 查询所有错题（错题本） */
    @Query("SELECT * FROM quiz_records WHERE is_wrong_booked = 1 ORDER BY id DESC")
    LiveData<List<QuizRecord>> getAllWrongBook();

    /** 同步查询所有错题 */
    @Query("SELECT * FROM quiz_records WHERE is_wrong_booked = 1 ORDER BY id DESC")
    List<QuizRecord> loadAllWrongBookSync();

    /** 查询某模块的错题 */
    @Query("SELECT * FROM quiz_records WHERE mode_id = :modeId AND is_wrong_booked = 1 ORDER BY id DESC")
    List<QuizRecord> getWrongByMode(String modeId);

    /** 错题总数 */
    @Query("SELECT COUNT(*) FROM quiz_records WHERE is_wrong_booked = 1")
    int getWrongCount();

    /** 移出错题本（不删除记录，仅标记） */
    @Query("UPDATE quiz_records SET is_wrong_booked = 0 WHERE id = :id")
    void removeFromWrongBook(int id);

    // ====== 统计 ======

    /** 总答题数 */
    @Query("SELECT COUNT(*) FROM quiz_records")
    int getTotalCount();

    /** 总正确数 */
    @Query("SELECT COUNT(*) FROM quiz_records WHERE is_correct = 1")
    int getTotalCorrect();

    /** 清空某模块记录 */
    @Query("DELETE FROM quiz_records WHERE mode_id = :modeId")
    void deleteByMode(String modeId);

    /** 清空全部记录 */
    @Query("DELETE FROM quiz_records")
    void deleteAll();

    // ====== 按日期统计 ======

    /** 查询某日期范围内的答题数（timestamp毫秒） */
    @Query("SELECT COUNT(*) FROM quiz_records WHERE timestamp >= :startOfDay AND timestamp < :endOfDay")
    int getCountByDateRange(long startOfDay, long endOfDay);
}
