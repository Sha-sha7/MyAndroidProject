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

import java.util.Collections;

import com.bumptech.glide.Glide;
import com.example.myfristdemo.NovelDetailActivity;
import com.example.myfristdemo.R;
import com.example.myfristdemo.api.ApiClient;
import com.example.myfristdemo.api.ApiService;
import com.example.myfristdemo.api.model.ApiResponse;
import com.example.myfristdemo.api.model.NovelItem;
import com.example.myfristdemo.api.model.NovelListData;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 轻小说 Tab - 小说列表页（从服务器加载）
 */
public class NovelFragment extends Fragment {

    private ApiService apiService;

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
        loadNovelList();
    }

    /**
     * 从远程API加载小说列表并动态创建卡片
     */
    private void loadNovelList() {
        if (getContext() == null) return;

        Map<String, String> params = new HashMap<>();
        params.put("page", "1");
        params.put("limit", "50");

        apiService.getNovelList(params).enqueue(new retrofit2.Callback<ApiResponse<NovelListData>>() {
            @Override
            public void onResponse(retrofit2.Call<ApiResponse<NovelListData>> call,
                                   retrofit2.Response<ApiResponse<NovelListData>> response) {
                if (getView() == null || !isAdded()) return;

                ApiResponse<NovelListData> body = response.body();
                if (body != null && body.isSuccess() && body.getData() != null && body.getData().getList() != null) {
                    renderNovelCards(body.getData().getList());
                }
            }

            @Override
            public void onFailure(retrofit2.Call<ApiResponse<NovelListData>> call, Throwable t) {
                if (getContext() == null) return;
                android.widget.Toast.makeText(getContext(),
                        "小说列表加载失败: " + t.getMessage(), android.widget.Toast.LENGTH_LONG).show();
            }
        });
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
