package com.example.myfristdemo.data;

import android.content.Context;
import android.util.Log;

import com.example.myfristdemo.model.Chapter;
import com.example.myfristdemo.model.Novel;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 小说数据仓库
 * 封装 NovelDao 和 ChapterDao 操作
 */
public class NovelRepository {

    private final NovelDao novelDao;
    private final ChapterDao chapterDao;
    private static final String TAG = "NovelRepository";

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public NovelRepository(Context context) {
        AppDatabase db = AppDatabase.getInstance(context);
        this.novelDao = db.novelDao();
        this.chapterDao = db.chapterDao();
    }

    // ====== 小说操作 ======

    public List<Novel> getAllNovels() {
        return novelDao.loadAllNovelsSync();
    }

    public Novel findById(int id) {
        return novelDao.findById(id);
    }

    public void insert(Novel novel) {
        executor.execute(() -> novelDao.insert(novel));
    }

    public void insertAll(List<Novel> novels) {
        executor.execute(() -> novelDao.insertAll(novels));
    }

    public int getNovelCount() {
        return novelDao.getCount();
    }

    public void deleteAll() {
        executor.execute(() -> novelDao.deleteAll());
    }

    // ====== 章节操作 ======

    public List<Chapter> getChaptersByNovel(int novelId) {
        return chapterDao.loadChaptersByNovelSync(novelId);
    }

    public Chapter findChapterById(int chapterId) {
        return chapterDao.findById(chapterId);
    }

    public void insertChapter(Chapter chapter) {
        executor.execute(() -> chapterDao.insert(chapter));
    }

    public void insertAllChapters(List<Chapter> chapters) {
        executor.execute(() -> chapterDao.insertAll(chapters));
    }

    public int getChapterCount(int novelId) {
        return chapterDao.getCountByNovel(novelId);
    }
}
