package com.example.myfristdemo;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myfristdemo.api.ApiClient;
import com.example.myfristdemo.api.ApiService;
import com.example.myfristdemo.api.model.ApiResponse;
import com.example.myfristdemo.api.model.ChapterContentData;
import com.example.myfristdemo.data.NovelRepository;
import com.example.myfristdemo.model.Chapter;

/**
 * 阅读页面 - 从服务器加载章节正文，支持翻页、字号调节
 */
public class ReadingActivity extends AppCompatActivity {

    private int novelId;
    private int currentPos;
    private int totalChapters;
    private int currentChapterId;
    private ApiService apiService;
    private NovelRepository novelRepository;

    // 相邻章节ID缓存（从API返回的prev/next获取）
    private int prevChapterId = -1;
    private int nextChapterId = -1;

    // 字号范围
    private static final int FONT_SIZE_MIN = 14;
    private static final int FONT_SIZE_MAX = 26;
    private int currentFontSize = 17;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reading);

        novelId = getIntent().getIntExtra("novel_id", 0);
        currentChapterId = getIntent().getIntExtra("chapter_id", 0);
        currentPos = getIntent().getIntExtra("chapter_position", 0);
        totalChapters = getIntent().getIntExtra("total_chapters", 1);

        apiService = ApiClient.getApiService();
        novelRepository = new NovelRepository(this);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        // 字号调节按钮
        findViewById(R.id.btnFontSmall).setOnClickListener(v -> changeFontSize(-2));
        findViewById(R.id.btnFontLarge).setOnClickListener(v -> changeFontSize(2));

        // 上一章 / 下一章
        findViewById(R.id.btnPrevChapter).setOnClickListener(v -> switchToPrev());
        findViewById(R.id.btnNextChapter).setOnClickListener(v -> switchToNext());

        // 加载章节内容（本地优先 → 网络兜底）
        loadChapter(currentChapterId);
        updateNavButtons();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    /**
     * 加载章节：优先查本地 Room 缓存，没有再走网络
     * 网络成功后自动存入本地（下次离线可读）
     */
    private void loadChapter(int chapterId) {
        if (chapterId <= 0) {
            showToast("已经是第一章了");
            return;
        }

        TextView tvContent = findViewById(R.id.tvContent);

        // 1️⃣ 先查本地缓存
        Chapter cached = novelRepository.findChapterById(chapterId);
        if (cached != null && !TextUtils.isEmpty(cached.getContent())) {
            // 本地有数据 → 直接渲染（离线可用）
            renderFromLocal(cached);
            return;
        }

        // 2️⃣ 本地没有 → 走网络
        tvContent.setText("正在加载...");

        apiService.getChapterContent(novelId, chapterId).enqueue(
                new retrofit2.Callback<ApiResponse<ChapterContentData>>() {
                    @Override
                    public void onResponse(retrofit2.Call<ApiResponse<ChapterContentData>> call,
                                           retrofit2.Response<ApiResponse<ChapterContentData>> response) {
                        ApiResponse<ChapterContentData> body = response.body();
                        if (body != null && body.isSuccess() && body.getData() != null) {
                            ChapterContentData data = body.getData();

                            // 网络成功 → 存入本地缓存（自动缓存已读章节）
                            saveChapterToLocal(data);

                            renderChapter(data);
                        } else {
                            String msg = (body != null) ? body.getMsg() : "加载失败";
                            tvContent.setText("（" + msg + "）");
                        }
                    }

                    @Override
                    public void onFailure(retrofit2.Call<ApiResponse<ChapterContentData>> call, Throwable t) {
                        tvContent.setText("（网络加载失败，请检查连接）");
                        showToast("网络错误: " + t.getMessage());
                    }
                });
    }

    /**
     * 渲染本地缓存的章节数据
     */
    private void renderFromLocal(Chapter chapter) {
        currentChapterId = chapter.getId();

        ScrollView scrollView = findViewById(R.id.scrollView);
        scrollView.scrollTo(0, 0);

        TextView tvTitle = findViewById(R.id.tvChapterTitle);
        tvTitle.setText(chapter.getTitle());

        TextView tvContent = findViewById(R.id.tvContent);
        tvContent.setText(chapter.getContent());
        tvContent.setTextSize(currentFontSize);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(
                    chapter.getTitle() + " (" + (currentPos + 1) + "/" + totalChapters + ")");
        }
        updateNavButtons();
    }

    /**
     * 将网络获取的章节存入 Room 本地数据库
     */
    private void saveChapterToLocal(ChapterContentData data) {
        Chapter chapter = new Chapter();
        chapter.setId(data.getId());
        chapter.setNovelId(novelId);
        chapter.setChapterOrder(data.getChapter_order());
        chapter.setTitle(data.getTitle());
        chapter.setContent(data.getContent());
        novelRepository.insertChapter(chapter);
    }

    /**
     * 渲染章节内容到UI
     */
    private void renderChapter(ChapterContentData data) {
        currentChapterId = data.getId();

        // 保存相邻章节ID
        if (data.getPrevChapter() != null) {
            prevChapterId = data.getPrevChapter().getId();
        } else {
            prevChapterId = -1;
        }
        if (data.getNextChapter() != null) {
            nextChapterId = data.getNextChapter().getId();
        } else {
            nextChapterId = -1;
        }

        // 滚回顶部
        ScrollView scrollView = findViewById(R.id.scrollView);
        scrollView.scrollTo(0, 0);

        // 标题
        TextView tvTitle = findViewById(R.id.tvChapterTitle);
        tvTitle.setText(data.getTitle());

        // 正文
        TextView tvContent = findViewById(R.id.tvContent);
        String rawContent = data.getContent();
        if (!TextUtils.isEmpty(rawContent)) {
            tvContent.setText(rawContent);
            tvContent.setTextSize(currentFontSize);
        } else {
            tvContent.setText("（本章内容暂无）");
        }

        // 更新标题栏
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(
                    data.getTitle() + " (" + (currentPos + 1) + "/" + totalChapters + ")"
            );
        }

        // 更新翻页按钮状态
        updateNavButtons();
    }

    /**
     * 上一章
     */
    private void switchToPrev() {
        if (prevChapterId <= 0) {
            showToast("已经是第一章了");
            return;
        }
        currentPos = Math.max(0, currentPos - 1);
        loadChapter(prevChapterId);
    }

    /**
     * 下一章
     */
    private void switchToNext() {
        if (nextChapterId <= 0) {
            showToast("已经是最后一章了");
            return;
        }
        currentPos = Math.min(totalChapters - 1, currentPos + 1);
        loadChapter(nextChapterId);
    }

    /**
     * 更新翻页按钮状态
     */
    private void updateNavButtons() {
        findViewById(R.id.btnPrevChapter).setEnabled(prevChapterId > 0);
        findViewById(R.id.btnNextChapter).setEnabled(nextChapterId > 0);
    }

    /**
     * 调节字号
     */
    private void changeFontSize(int delta) {
        currentFontSize += delta;
        if (currentFontSize < FONT_SIZE_MIN) currentFontSize = FONT_SIZE_MIN;
        if (currentFontSize > FONT_SIZE_MAX) currentFontSize = FONT_SIZE_MAX;

        TextView tvContent = findViewById(R.id.tvContent);
        tvContent.setTextSize(currentFontSize);
    }

    private void showToast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}
