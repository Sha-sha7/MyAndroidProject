package com.example.myfristdemo;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.myfristdemo.api.ApiClient;
import com.example.myfristdemo.api.ApiService;
import com.example.myfristdemo.api.model.ApiResponse;
import com.example.myfristdemo.api.model.ChapterContentData;
import com.example.myfristdemo.api.model.NovelDetailData;
import com.example.myfristdemo.data.NovelRepository;
import com.example.myfristdemo.model.Chapter;
import com.example.myfristdemo.model.Novel;

import java.util.ArrayList;
import java.util.List;

/**
 * 小说详情页 - 从服务器加载封面、简介和章节目录
 */
public class NovelDetailActivity extends AppCompatActivity {

    private int novelId;
    private ApiService apiService;
    private NovelRepository repository;

    // 缓存章节列表（用于下载）
    private List<NovelDetailData.ChapterSummary> chapterList = new ArrayList<>();

    // UI 控件
    private ImageButton btnDownload;
    private TextView tvDownloadStatus;
    private LinearLayout downloadBar;

    // 是否正在下载中（防止重复点击）
    private boolean isDownloading = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_novel_detail);

        novelId = getIntent().getIntExtra("novel_id", 0);
        String title = getIntent().getStringExtra("novel_title");

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(title != null ? title : "小说详情");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        apiService = ApiClient.getApiService();
        repository = new NovelRepository(this);

        // 下载按钮
        btnDownload = findViewById(R.id.btnDownload);
        tvDownloadStatus = findViewById(R.id.tvDownloadStatus);
        btnDownload.setOnClickListener(v -> showDownloadOptions());

        loadNovelData();
        updateDownloadStatus();
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    /**
     * 加载小说详情：本地优先 → 网络刷新
     */
    private void loadNovelData() {
        // 1️⃣ 先查本地缓存
        Novel localNovel = repository.findById(novelId);
        if (localNovel != null) {
            renderFromLocal(localNovel);
        }

        // 2️⃣ 再请求网络（刷新数据）
        apiService.getNovelDetail(novelId).enqueue(new retrofit2.Callback<ApiResponse<NovelDetailData>>() {
            @Override
            public void onResponse(retrofit2.Call<ApiResponse<NovelDetailData>> call,
                                   retrofit2.Response<ApiResponse<NovelDetailData>> response) {
                ApiResponse<NovelDetailData> body = response.body();
                if (body != null && body.isSuccess() && body.getData() != null) {
                    // 网络成功 → 渲染最新数据
                    renderDetail(body.getData());
                    saveDetailToLocal(body.getData());  // 缓存到本地
                } else if (localNovel == null) {
                    // 本地也没有才提示错误
                    String msg = (body != null) ? body.getMsg() : "加载失败";
                    showToast(msg);
                }
            }

            @Override
            public void onFailure(retrofit2.Call<ApiResponse<NovelDetailData>> call, Throwable t) {
                // 网络失败：本地有数据就静默使用本地
                if (localNovel == null) {
                    showToast("网络错误: " + t.getMessage());
                }
            }
        });
    }

    /**
     * 从本地 Room 缓存渲染详情页（断网可用的回退）
     */
    private void renderFromLocal(Novel novel) {
        // 基本信息从本地 Novel 实体取
        ((TextView) findViewById(R.id.tvNovelTitle)).setText(novel.getTitle());
        ((TextView) findViewById(R.id.tvNovelAuthor)).setText("作者：" + novel.getAuthor());
        ((TextView) findViewById(R.id.tvNovelCategory)).setText(novel.getCategory());
        ((TextView) findViewById(R.id.tvNovelStatus)).setText(novel.getStatus());
        ((TextView) findViewById(R.id.tvNovelWordCount)).setText(formatWordCount(novel.getWordCount()));
        ((TextView) findViewById(R.id.tvNovelDesc)).setText(novel.getDescription());

        // 封面：尝试用 coverResName 找 drawable 资源
        ImageView imgCover = findViewById(R.id.imgNovelCover);
        int resId = getResources().getIdentifier(
                novel.getCoverResName(), "drawable", getPackageName());
        Glide.with(this).load(resId > 0 ? resId : R.drawable.book_chinese_placeholder)
                .placeholder(R.drawable.book_chinese_placeholder)
                .error(R.drawable.book_chinese_placeholder).centerCrop().into(imgCover);

        // 章节目录从本地 Chapter 表取
        List<Chapter> chapters = repository.getChaptersByNovel(novelId);
        if (!chapters.isEmpty()) {
            chapterList.clear();  // 清空后填充为 ChapterSummary 格式
            List<NovelDetailData.ChapterSummary> summaryList = new ArrayList<>();
            for (Chapter ch : chapters) {
                NovelDetailData.ChapterSummary cs = new NovelDetailData.ChapterSummary();
                cs.setId(ch.getId());
                cs.setChapter_order(ch.getChapterOrder());
                cs.setTitle(ch.getTitle());
                cs.setWord_count(0);  // 本地没有精确字数
                summaryList.add(cs);
            }
            chapterList.addAll(summaryList);

            ListView listView = findViewById(R.id.chapterListView);
            ChapterAdapter adapter = new ChapterAdapter(this, summaryList, novelId);
            listView.setAdapter(adapter);

            final int total = summaryList.size();
            listView.setOnItemClickListener((parent, view, position, id) -> {
                openReadingPage(summaryList.get(position).getId(), position, total);
            });
        }

        updateDownloadStatus();

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(novel.getTitle() + "（离线）");
        }
    }

    /**
     * 将网络获取的小说详情缓存到本地（仅基本信息，章节正文由下载功能处理）
     */
    private void saveDetailToLocal(NovelDetailData detail) {
        Novel novel = new Novel();
        novel.setId(detail.getId());
        novel.setTitle(detail.getTitle());
        novel.setAuthor(detail.getAuthor());
        novel.setCoverResName(detail.getCover_url());
        novel.setCategory(detail.getCategory());
        novel.setDescription(detail.getDescription());
        novel.setWordCount(detail.getWord_count());
        novel.setChapterCount(detail.getChapters() != null ? detail.getChapters().size() : 0);
        novel.setStatus(detail.getStatus());
        repository.insert(novel);

        // 恢复正常标题栏
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(detail.getTitle());
        }
    }

    /**
     * 渲染小说详情数据到UI
     */
    private void renderDetail(NovelDetailData detail) {
        // 封面
        ImageView imgCover = findViewById(R.id.imgNovelCover);
        String coverUrl = detail.getCover_url();
        if (coverUrl != null && !coverUrl.isEmpty()) {
            // 相对路径 → 拼接完整的服务器地址
            if (!coverUrl.startsWith("http")) {
                coverUrl = ApiClient.getBaseUrl() + coverUrl;
            }
            Glide.with(NovelDetailActivity.this)
                    .load(coverUrl)
                    .placeholder(R.drawable.book_chinese_placeholder)
                    .error(R.drawable.book_chinese_placeholder)
                    .centerCrop()
                    .into(imgCover);
        }

        // 基本信息
        ((TextView) findViewById(R.id.tvNovelTitle)).setText(detail.getTitle());
        ((TextView) findViewById(R.id.tvNovelAuthor)).setText("作者：" + detail.getAuthor());
        ((TextView) findViewById(R.id.tvNovelCategory)).setText(detail.getCategory());
        ((TextView) findViewById(R.id.tvNovelStatus)).setText(detail.getStatus());
        ((TextView) findViewById(R.id.tvNovelWordCount)).setText(formatWordCount(detail.getWord_count()));
        ((TextView) findViewById(R.id.tvNovelDesc)).setText(detail.getDescription());

        // 章节列表
        List<NovelDetailData.ChapterSummary> chapters = detail.getChapters();
        if (chapters != null && !chapters.isEmpty()) {
            chapterList = new ArrayList<>(chapters);  // 保存供下载使用

            ListView listView = findViewById(R.id.chapterListView);
            ChapterAdapter adapter = new ChapterAdapter(this, chapters, novelId);
            listView.setAdapter(adapter);

            // 章节点击 → 跳转阅读页
            listView.setOnItemClickListener((parent, view, position, id) -> {
                NovelDetailData.ChapterSummary chapter = chapters.get(position);
                openReadingPage(chapter.getId(), position, chapters.size());
            });
        }
    }

    /**
     * 打开阅读页面
     */
    private void openReadingPage(int chapterId, int position, int totalChapters) {
        Intent intent = new Intent(this, ReadingActivity.class);
        intent.putExtra("novel_id", novelId);
        intent.putExtra("chapter_id", chapterId);
        intent.putExtra("chapter_position", position);
        intent.putExtra("total_chapters", totalChapters);
        startActivity(intent);
    }

    private void showToast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    private String formatWordCount(int count) {
        if (count >= 10000) {
            return String.format("%.1f万字", count / 10000.0);
        }
        return count + "字";
    }

    // ====== 缓存下载功能 ======

    /**
     * 更新下载状态显示（本地已缓存章节数）
     */
    private void updateDownloadStatus() {
        int cachedCount = repository.getChapterCount(novelId);
        int totalCount = chapterList.size();
        if (cachedCount > 0 && totalCount > 0) {
            tvDownloadStatus.setText("已缓存 " + cachedCount + "/" + totalCount + " 章");
        } else {
            tvDownloadStatus.setText("");
        }
    }

    /**
     * 点击下载按钮 → 弹出选项：逐章下载 / 一键全本
     */
    private void showDownloadOptions() {
        if (chapterList.isEmpty()) {
            showToast("暂无章节信息");
            return;
        }
        if (isDownloading) {
            showToast("正在下载中，请稍候...");
            return;
        }

        String[] items = {"📥 逐章下载（推荐）", "⬇️ 一键全本下载"};
        new AlertDialog.Builder(this)
                .setTitle("离线缓存")
                .setItems(items, (dialog, which) -> {
                    if (which == 0) {
                        showChapterPickerDialog();
                    } else {
                        startFullDownload();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    /**
     * 逐章下载：弹出章节选择对话框
     */
    private void showChapterPickerDialog() {
        int cachedCount = repository.getChapterCount(novelId);

        // 构建多选列表：每项格式为 "第N章 标题 [已缓存]"
        CharSequence[] items = new CharSequence[chapterList.size()];
        boolean[] checkedItems = new boolean[chapterList.size()];
        for (int i = 0; i < chapterList.size(); i++) {
            NovelDetailData.ChapterSummary ch = chapterList.get(i);
            boolean isCached = repository.findChapterById(ch.getId()) != null;
            checkedItems[i] = isCached;  // 已缓存的默认选中
            items[i] = (i + 1) + ". " + ch.getTitle() + (isCached ? " ✅" : "");
        }

        new AlertDialog.Builder(this)
                .setTitle("选择要缓存的章节（已缓存 " + cachedCount + "/" + chapterList.size() + "）")
                .setMultiChoiceItems(items, checkedItems, (dialog, which, isChecked) -> {})
                .setPositiveButton("开始下载", (dialog, which) -> {
                    // 收集用户选中的未缓存章节
                    List<NovelDetailData.ChapterSummary> toDownload = new ArrayList<>();
                    for (int i = 0; i < checkedItems.length; i++) {
                        if (checkedItems[i]) {
                            Chapter existing = repository.findChapterById(chapterList.get(i).getId());
                            if (existing == null) {  // 只下载未缓存的
                                toDownload.add(chapterList.get(i));
                            }
                        }
                    }
                    if (toDownload.isEmpty()) {
                        showToast("所选章节均已缓存~");
                    } else {
                        startBatchDownload(toDownload);
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    /**
     * 开始批量下载选中的章节（逐章模式）
     */
    private void startBatchDownload(List<NovelDetailData.ChapterSummary> chaptersToDownload) {
        isDownloading = true;
        final int total = chaptersToDownload.size();
        final int[] completed = {0};

        showToast("开始下载 " + total + " 章...");

        for (int i = 0; i < total; i++) {
            NovelDetailData.ChapterSummary ch = chaptersToDownload.get(i);
            final int currentIdx = i;

            apiService.getChapterContent(novelId, ch.getId()).enqueue(
                    new retrofit2.Callback<ApiResponse<ChapterContentData>>() {
                        @Override
                        public void onResponse(retrofit2.Call<ApiResponse<ChapterContentData>> call,
                                               retrofit2.Response<ApiResponse<ChapterContentData>> response) {
                            completed[0]++;
                            ApiResponse<ChapterContentData> body = response.body();
                            if (body != null && body.isSuccess() && body.getData() != null) {
                                ChapterContentData data = body.getData();

                                // 存入 Room 本地数据库
                                Chapter chapter = new Chapter();
                                chapter.setId(data.getId());
                                chapter.setNovelId(novelId);
                                chapter.setChapterOrder(currentIdx + 1);
                                chapter.setTitle(data.getTitle());
                                chapter.setContent(data.getContent());
                                repository.insertChapter(chapter);
                            }

                            // 更新进度
                            tvDownloadStatus.setText("下载中 " + completed[0] + "/" + total);

                            // 全部完成
                            if (completed[0] >= total) {
                                isDownloading = false;
                                updateDownloadStatus();
                                showToast("缓存完成！共 " + completed[0] + " 章");
                            }
                        }

                        @Override
                        public void onFailure(retrofit2.Call<ApiResponse<ChapterContentData>> call, Throwable t) {
                            completed[0]++;
                            tvDownloadStatus.setText("下载中 " + completed[0] + "/" + total + "(有失败)");
                            if (completed[0] >= total) {
                                isDownloading = false;
                                updateDownloadStatus();
                                showToast("下载完成，部分章节可能失败");
                            }
                        }
                    });
        }
    }

    /**
     * 一键全本下载所有章节
     */
    private void startFullDownload() {
        if (chapterList.isEmpty()) return;
        startBatchDownload(new ArrayList<>(chapterList));
    }
}
