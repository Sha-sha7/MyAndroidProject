package com.example.myfristdemo;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.myfristdemo.api.ApiClient;
import com.example.myfristdemo.api.ApiService;
import com.example.myfristdemo.api.model.ApiResponse;
import com.example.myfristdemo.api.model.NovelDetailData;

import java.util.List;

/**
 * 小说详情页 - 从服务器加载封面、简介和章节目录
 */
public class NovelDetailActivity extends AppCompatActivity {

    private int novelId;
    private ApiService apiService;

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
        loadNovelData();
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
     * 从远程API加载小说信息和章节列表
     */
    private void loadNovelData() {
        apiService.getNovelDetail(novelId).enqueue(new retrofit2.Callback<ApiResponse<NovelDetailData>>() {
            @Override
            public void onResponse(retrofit2.Call<ApiResponse<NovelDetailData>> call,
                                   retrofit2.Response<ApiResponse<NovelDetailData>> response) {
                ApiResponse<NovelDetailData> body = response.body();
                if (body != null && body.isSuccess() && body.getData() != null) {
                    renderDetail(body.getData());
                } else {
                    String msg = (body != null) ? body.getMsg() : "加载失败";
                    showToast(msg);
                }
            }

            @Override
            public void onFailure(retrofit2.Call<ApiResponse<NovelDetailData>> call, Throwable t) {
                showToast("网络错误: " + t.getMessage());
            }
        });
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
            ((TextView) findViewById(R.id.tvChapterCount)).setText("共 " + chapters.size() + " 章");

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
}
