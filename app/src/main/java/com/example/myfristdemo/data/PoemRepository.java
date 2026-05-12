package com.example.myfristdemo.data;

import android.content.Context;
import android.util.Log;

import com.example.myfristdemo.BaseApplication;
import com.example.myfristdemo.model.Poem;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 诗词数据仓库
 * 封装对 DAO 的操作，作为 ViewModel 和 UI 层之间的中间层
 */
public class PoemRepository {

    private final PoemDao poemDao;
    private static final String TAG = "PoemRepository";

    // 单线程池用于数据库写入操作
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public PoemRepository(Context context) {
        AppDatabase db = AppDatabase.getInstance(context);
        this.poemDao = db.poemDao();
    }

    /**
     * 同步获取所有诗词列表
     */
    public List<Poem> getAllPoems() {
        return poemDao.loadAllPoemsSync();
    }

    /**
     * 根据标题查找诗词
     */
    public Poem findByTitle(String title) {
        return poemDao.findByTitle(title);
    }

    /**
     * 根据 ID 查找诗词
     */
    public Poem findById(int id) {
        return poemDao.findById(id);
    }

    /**
     * 插入一首诗词（异步）
     */
    public void insert(Poem poem) {
        executor.execute(() -> poemDao.insert(poem));
    }

    /**
     * 批量插入诗词（异步）
     */
    public void insertAll(List<Poem> poems) {
        executor.execute(() -> poemDao.insertAll(poems));
    }

    /**
     * 更新诗词（异步）
     */
    public void update(Poem poem) {
        executor.execute(() -> poemDao.update(poem));
    }

    /**
     * 切换收藏状态
     */
    public void toggleFavorite(int id) {
        executor.execute(() -> {
            Poem poem = poemDao.findById(id);
            if (poem != null) {
                poem.setFavorite(!poem.isFavorite());
                poemDao.update(poem);
            }
        });
    }

    /**
     * 获取诗词数量（同步）
     */
    public int getPoemCount() {
        return poemDao.getCount();
    }

    /**
     * 清空所有数据（异步）
     */
    public void deleteAll() {
        executor.execute(() -> poemDao.deleteAll());
    }
}
