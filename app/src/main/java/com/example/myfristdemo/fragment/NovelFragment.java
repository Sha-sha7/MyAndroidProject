package com.example.myfristdemo.fragment;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import java.util.ArrayList;
import java.util.Collections;

import com.bumptech.glide.Glide;
import com.example.myfristdemo.NovelDetailActivity;
import com.example.myfristdemo.R;
import com.example.myfristdemo.api.ApiClient;
import com.example.myfristdemo.api.ApiService;
import com.example.myfristdemo.api.model.ApiResponse;
import com.example.myfristdemo.api.model.NovelItem;
import com.example.myfristdemo.api.model.NovelListData;
import com.example.myfristdemo.data.NovelRepository;
import com.example.myfristdemo.model.Novel;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 轻小说 Tab - 小说列表页（从服务器加载）
 */
public class NovelFragment extends Fragment {

    private ApiService apiService;
    private SwipeRefreshLayout swipeRefreshLayout;
    private NovelRepository novelRepository;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_novel, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        apiService = ApiClient.getApiService();
        novelRepository = new NovelRepository(getContext());

        // 绑定下拉刷新
        swipeRefreshLayout = view.findViewById(R.id.swipeRefresh);
        swipeRefreshLayout.setColorSchemeColors(0xFF6B5B95);
        swipeRefreshLayout.setOnRefreshListener(() -> loadNovelList());

        loadNovelList();
    }

    /**
     * 加载小说列表：本地优先 → 网络刷新 → 自动缓存到 Room
     */
    private void loadNovelList() {
        if (getContext() == null) return;

        // 1️⃣ 先查本地缓存（断网也能显示）
        List<Novel> cachedNovels = novelRepository.getAllNovels();
        if (!cachedNovels.isEmpty()) {
            renderFromLocalCache(cachedNovels);
        }

        // 2️⃣ 再请求网络（刷新数据）
        Map<String, String> params = new HashMap<>();
        params.put("page", "1");
        params.put("limit", "50");

        apiService.getNovelList(params).enqueue(new retrofit2.Callback<ApiResponse<NovelListData>>() {
            @Override
            public void onResponse(retrofit2.Call<ApiResponse<NovelListData>> call,
                                   retrofit2.Response<ApiResponse<NovelListData>> response) {
                swipeRefreshLayout.setRefreshing(false);
                if (getView() == null || !isAdded()) return;

                ApiResponse<NovelListData> body = response.body();
                if (body != null && body.isSuccess() && body.getData() != null && body.getData().getList() != null) {
                    List<NovelItem> novels = body.getData().getList();

                    // 3️⃣ 网络成功 → 渲染 + 存入本地缓存
                    renderNovelCards(novels);
                    saveToLocalCache(novels);
                } else if (cachedNovels.isEmpty()) {
                    // 本地也没数据 + 网络失败 → 提示错误
                    if (getContext() != null)
                        android.widget.Toast.makeText(getContext(),
                                body != null ? body.getMsg() : "加载失败",
                                android.widget.Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(retrofit2.Call<ApiResponse<NovelListData>> call, Throwable t) {
                swipeRefreshLayout.setRefreshing(false);
                // 网络失败：如果本地有数据就静默使用本地，否则才提示
                if (cachedNovels.isEmpty() && getContext() != null) {
                    android.widget.Toast.makeText(getContext(),
                            "网络连接失败，请检查网络", android.widget.Toast.LENGTH_LONG).show();
                }
            }
        });
    }

    /**
     * 从本地 Room 缓存渲染卡片列表
     */
    private void renderFromLocalCache(List<Novel> novels) {
        LinearLayout container = getView().findViewById(R.id.novelListContainer);
        container.removeAllViews();

        Collections.reverse(novels);

        for (Novel novel : novels) {
            View cardView = LayoutInflater.from(getContext())
                    .inflate(R.layout.item_novel, container, false);

            ((TextView) cardView.findViewById(R.id.tvNovelTitle)).setText(novel.getTitle());
            ((TextView) cardView.findViewById(R.id.tvNovelAuthor)).setText("✍ " + novel.getAuthor());
            ((TextView) cardView.findViewById(R.id.tvNovelCategory)).setText(novel.getCategory());

            String desc = novel.getDescription();
            if (desc != null && desc.length() > 60) desc = desc.substring(0, 60) + "...";
            ((TextView) cardView.findViewById(R.id.tvNovelDescShort)).setText(desc);

            ((TextView) cardView.findViewById(R.id.tvNovelMeta)).setText(
                    formatWordCount(novel.getWordCount()) + " · " + novel.getChapterCount() + "章");

            ImageView imgCover = cardView.findViewById(R.id.imgNovelCover);
            int coverResId = getResources().getIdentifier(
                    novel.getCoverResName(), "drawable", getContext().getPackageName());
            Glide.with(NovelFragment.this)
                    .load(coverResId > 0 ? coverResId : R.drawable.book_chinese_placeholder)
                    .placeholder(R.drawable.book_chinese_placeholder)
                    .error(R.drawable.book_chinese_placeholder)
                    .override(160, 220).centerCrop()
                    .into(imgCover);

            final int nId = novel.getId();
            final String title = novel.getTitle();
            cardView.setOnClickListener(v -> {
                if (getContext() != null) {
                    Intent intent = new Intent(getContext(), NovelDetailActivity.class);
                    intent.putExtra("novel_id", nId);
                    intent.putExtra("novel_title", title);
                    startActivity(intent);
                }
            });

            container.addView(cardView);
        }
    }

    /**
     * 将网络获取的小说列表存入 Room 本地缓存
     */
    private void saveToLocalCache(List<NovelItem> apiNovels) {
        List<Novel> toSave = new ArrayList<>();
        for (NovelItem item : apiNovels) {
            Novel novel = new Novel();
            novel.setId(item.getId());
            novel.setTitle(item.getTitle());
            novel.setAuthor(item.getAuthor());
            novel.setCoverResName(item.getCover_url());  // 存 URL 作为标识
            novel.setCategory(item.getCategory());
            novel.setDescription(item.getDescription());
            novel.setWordCount(item.getWord_count());
            novel.setChapterCount(item.getChapter_count());
            novel.setStatus(item.getStatus());
            toSave.add(novel);
        }
        // 先清空旧缓存再插入新的（保持同步）
        novelRepository.deleteAll();
        novelRepository.insertAll(toSave);
    }

    /**
     * 渲染小说卡片列表
     */
    private void renderNovelCards(List<NovelItem> novels) {
        LinearLayout container = getView().findViewById(R.id.novelListContainer);
        container.removeAllViews();

        // 倒序排列（与数据库顺序相反）
        Collections.reverse(novels);

        for (NovelItem novel : novels) {
            View cardView = LayoutInflater.from(getContext())
                    .inflate(R.layout.item_novel, container, false);

            // 填充数据
            TextView tvTitle = cardView.findViewById(R.id.tvNovelTitle);
            tvTitle.setText(novel.getTitle());

            TextView tvAuthor = cardView.findViewById(R.id.tvNovelAuthor);
            tvAuthor.setText("✍ " + novel.getAuthor());

            TextView tvCategory = cardView.findViewById(R.id.tvNovelCategory);
            tvCategory.setText(novel.getCategory());

            TextView tvDesc = cardView.findViewById(R.id.tvNovelDescShort);
            String desc = novel.getDescription();
            if (desc != null && desc.length() > 60) {
                desc = desc.substring(0, 60) + "...";
            }
            tvDesc.setText(desc);

            TextView tvMeta = cardView.findViewById(R.id.tvNovelMeta);
            tvMeta.setText(formatWordCount(novel.getWord_count()) + " · " + novel.getChapter_count() + "章");

            // 封面图
            ImageView imgCover = cardView.findViewById(R.id.imgNovelCover);
            String coverUrl = novel.getCover_url();
            if (coverUrl != null && !coverUrl.isEmpty()) {
                // 相对路径 → 拼接完整的服务器地址
                if (!coverUrl.startsWith("http")) {
                    coverUrl = ApiClient.getBaseUrl() + coverUrl;
                }
                Glide.with(NovelFragment.this)
                        .load(coverUrl)
                        .placeholder(R.drawable.book_chinese_placeholder)
                        .error(R.drawable.book_chinese_placeholder)
                        .override(160, 220)
                        .centerCrop()
                        .into(imgCover);
            } else {
                Glide.with(NovelFragment.this)
                        .load(R.drawable.book_chinese_placeholder)
                        .override(160, 220)
                        .centerCrop()
                        .into(imgCover);
            }

            // 点击跳转到详情页
            final int novelId = novel.getId();
            final String title = novel.getTitle();
            cardView.setOnClickListener(v -> {
                if (getContext() != null) {
                    Intent intent = new Intent(getContext(), NovelDetailActivity.class);
                    intent.putExtra("novel_id", novelId);
                    intent.putExtra("novel_title", title);
                    startActivity(intent);
                }
            });

            container.addView(cardView);
        }
    }

    private String formatWordCount(int count) {
        if (count >= 10000) {
            return String.format("%.1f万字", count / 10000.0);
        }
        return count + "字";
    }
}
