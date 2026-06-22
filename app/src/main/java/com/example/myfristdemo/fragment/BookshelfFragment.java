package com.example.myfristdemo.fragment;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.example.myfristdemo.FavoritesActivity;
import com.example.myfristdemo.R;
import com.example.myfristdemo.SubjectActivity;
import com.example.myfristdemo.data.PoemRepository;
import com.example.myfristdemo.model.Poem;

import java.util.ArrayList;
import java.util.List;

/**
 * 书架 Tab - 展示诗词列表
 */
public class BookshelfFragment extends Fragment {

    private String username;

    // 搜索控件
    private EditText etSearch;
    private ImageButton btnWebSearch;
    private TextView tvNoResult;

    // 缓存每首诗词的搜索关键词（标题 + 作者 + 名句），用于本地过滤
    private final List<String> poemKeywords = new ArrayList<>();

    private static final int[] ITEM_IDS = {
            R.id.item_jiangjinjiu,
            R.id.item_jiangchengzi,
            R.id.item_shanjuqiuming,
            R.id.item_denggao,
            R.id.item_yijianmei,
            R.id.item_yinjiu
    };

    private static final int[] IMAGE_VIEW_IDS = {
            R.id.img_jiangjinjiu,
            R.id.img_jiangchengzi,
            R.id.img_shanjuqiuming,
            R.id.img_denggao,
            R.id.img_yijianmei,
            R.id.img_yinjiu
    };

    // 每张卡片的标题、副标题（作者+名句）、类别 TextView
    private static final int[] TITLE_IDS = {
            R.id.tv_title_jiangjinjiu,
            R.id.tv_title_jiangchengzi,
            R.id.tv_title_shanjuqiuming,
            R.id.tv_title_denggao,
            R.id.tv_title_yijianmei,
            R.id.tv_title_yinjiu
    };
    private static final int[] SUBTITLE_IDS = {
            R.id.tv_sub_jiangjinjiu,
            R.id.tv_sub_jiangchengzi,
            R.id.tv_sub_shanjuqiuming,
            R.id.tv_sub_denggao,
            R.id.tv_sub_yijianmei,
            R.id.tv_sub_yinjiu
    };
    private static final int[] CATEGORY_IDS = {
            R.id.tv_cat_jiangjinjiu,
            R.id.tv_cat_jiangchengzi,
            R.id.tv_cat_shanjuqiuming,
            R.id.tv_cat_denggao,
            R.id.tv_cat_yijianmei,
            R.id.tv_cat_yinjiu
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_bookshelf, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // 接收用户信息（从主Activity传递）
        if (getArguments() != null) {
            username = getArguments().getString("username");
        }

        // 初始化搜索栏
        etSearch = view.findViewById(R.id.etSearch);
        btnWebSearch = view.findViewById(R.id.btnWebSearch);
        tvNoResult = view.findViewById(R.id.tvNoResult);

        setupSearchBar();



        // 加载诗词列表
        loadPoemsFromDatabase();

        // 我的收藏入口
        view.findViewById(R.id.item_favorites).setOnClickListener(v -> {
            if (getContext() != null) {
                Intent intent = new Intent(getContext(), FavoritesActivity.class);
                startActivity(intent);
            }
        });
    }

    /**
     * 从 Room 数据库加载所有诗词，填充到卡片列表中
     */
    private void loadPoemsFromDatabase() {
        if (getContext() == null) return;
        PoemRepository repository = new PoemRepository(getContext());
        List<Poem> poems = repository.getAllPoems();

        if (poems == null || poems.isEmpty()) return;

        for (int i = 0; i < poems.size() && i < IMAGE_VIEW_IDS.length; i++) {
            Poem poem = poems.get(i);

            // 封面图片
            ImageView imageView = getView().findViewById(IMAGE_VIEW_IDS[i]);
            if (imageView != null) {
                int coverResId = getCoverResourceId(poem.getCoverResName());
                Glide.with(this)
                        .load(coverResId)
                        .placeholder(R.drawable.book_chinese_placeholder)
                        .error(R.drawable.book_chinese_placeholder)
                        .override(240, 300)
                        .centerCrop()
                        .into(imageView);
            }

            // 标题
            TextView tvTitle = getView().findViewById(TITLE_IDS[i]);
            if (tvTitle != null) tvTitle.setText(poem.getTitle());

            // 副标题（作者 + 名句）
            TextView tvSub = getView().findViewById(SUBTITLE_IDS[i]);
            if (tvSub != null) {
                String authorShort = poem.getAuthor();
                if (authorShort.contains("（")) {
                    authorShort = authorShort.substring(0, authorShort.indexOf("（"));
                }
                tvSub.setText(authorShort + " · " + poem.getFamousLine());
            }

            // 类别
            TextView tvCat = getView().findViewById(CATEGORY_IDS[i]);
            if (tvCat != null) tvCat.setText(poem.getCategory());

            // 缓存搜索关键词：标题 + 作者 + 名句
            String authorShort = poem.getAuthor();
            if (authorShort.contains("（")) {
                authorShort = authorShort.substring(0, authorShort.indexOf("（"));
            }
            poemKeywords.add(
                    poem.getTitle() + " " + authorShort + " " + poem.getFamousLine()
            );

            // 点击事件
            getView().findViewById(ITEM_IDS[i]).setOnClickListener(
                    v -> openSubject(poem.getTitle())
            );
        }
    }

    private void openSubject(String title) {
        if (getContext() == null) return;
        Intent intent = new Intent(getContext(), SubjectActivity.class);
        intent.putExtra("subject_name", title);
        startActivity(intent);
    }

    private int getCoverResourceId(String resName) {
        if (resName == null || resName.isEmpty()) return R.drawable.book_chinese_placeholder;
        try {
            return getResources().getIdentifier(resName, "drawable", getContext().getPackageName());
        } catch (Exception e) {
            return R.drawable.book_chinese_placeholder;
        }
    }

    // ======== 搜索功能 ========
    private void setupSearchBar() {
        // 本地搜索：实时过滤
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterPoems(s.toString().trim());
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });

        // 网页搜索按钮 → 打开百度搜索
        btnWebSearch.setOnClickListener(v -> openWebSearch());
    }

    /**
     * 根据关键词过滤诗词卡片，不匹配的隐藏
     */
    private void filterPoems(String keyword) {
        if (getView() == null || poemKeywords.size() != ITEM_IDS.length) return;

        boolean hasMatch = false;
        for (int i = 0; i < ITEM_IDS.length; i++) {
            View item = getView().findViewById(ITEM_IDS[i]);
            if (item == null) continue;

            if (keyword.isEmpty()) {
                // 搜索为空 → 显示全部
                item.setVisibility(View.VISIBLE);
                hasMatch = true;
            } else {
                // 关键词匹配（标题 / 作者 / 名句）
                boolean match = poemKeywords.get(i).toLowerCase()
                        .contains(keyword.toLowerCase());
                item.setVisibility(match ? View.VISIBLE : View.GONE);
                if (match) hasMatch = true;
            }
        }

        // 显示/隐藏"无结果"提示
        tvNoResult.setVisibility(hasMatch || keyword.isEmpty() ? View.GONE : View.VISIBLE);
    }

    /**
     * 打开浏览器用百度搜索当前输入的关键词
     */
    private void openWebSearch() {
        String query = etSearch.getText().toString().trim();
        if (query.isEmpty()) {
            query = "古诗词";
        }

        try {
            String url = "https://www.baidu.com/s?wd=" + Uri.encode(query);
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(getContext(), "无法打开搜索", Toast.LENGTH_SHORT).show();
        }
    }
}
