package com.example.myfristdemo;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.bumptech.glide.Glide;
import com.example.myfristdemo.data.PoemRepository;
import com.example.myfristdemo.model.Poem;

import java.util.List;

/**
 * 收藏列表页 - 展示用户已收藏的所有诗词
 */
public class FavoritesActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_favorites);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.favoritesRoot), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // 返回按钮
        Button btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());

        // 加载收藏列表
        loadFavorites();
    }

    /**
     * 从数据库加载已收藏的诗词并动态生成卡片
     */
    private void loadFavorites() {
        PoemRepository repository = new PoemRepository(this);
        List<Poem> favorites = repository.getAllPoems();  // 同步获取全部

        LinearLayout container = findViewById(R.id.favoritesContainer);
        View emptyLayout = findViewById(R.id.emptyLayout);
        ScrollView scrollView = findViewById(R.id.favoritesList);

        if (favorites == null || favorites.isEmpty()) {
            emptyLayout.setVisibility(View.VISIBLE);
            scrollView.setVisibility(View.GONE);
            return;
        }

        // 过滤出已收藏的
        int favoriteCount = 0;
        for (Poem poem : favorites) {
            if (!poem.isFavorite()) continue;

            favoriteCount++;
            container.addView(createFavoriteCard(poem));
        }

        if (favoriteCount == 0) {
            emptyLayout.setVisibility(View.VISIBLE);
            scrollView.setVisibility(View.GONE);
        }
    }

    /**
     * 动态创建单个收藏诗词卡片
     */
    private View createFavoriteCard(Poem poem) {
        // 卡片外层容器
        LinearLayout card = new LinearLayout(this);
        card.setBackgroundResource(R.drawable.item_bg);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setClickable(true);
        card.setFocusable(true);
        int padPx = dpToPx(16);
        card.setPadding(padPx, padPx, padPx, padPx);

        LinearLayout.LayoutParams marginParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        marginParams.bottomMargin = dpToPx(12);
        card.setLayoutParams(marginParams);
        // 点击时背景变化效果通过 android:foreground 实现，此处省略（不影响功能）

        // 点击跳转到详情页
        card.setOnClickListener(v -> {
            Intent intent = new Intent(FavoritesActivity.this, SubjectActivity.class);
            intent.putExtra("subject_name", poem.getTitle());
            startActivity(intent);
        });

        // 封面图
        ImageView imageView = new ImageView(this);
        LinearLayout.LayoutParams imgParams = new LinearLayout.LayoutParams(dpToPx(80), dpToPx(100));
        imageView.setLayoutParams(imgParams);
        imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        imageView.setContentDescription(poem.getTitle());
        int coverResId = getCoverResourceId(poem.getCoverResName());
        Glide.with(this)
                .load(coverResId)
                .placeholder(R.drawable.book_chinese_placeholder)
                .override(80, 100)
                .centerCrop()
                .into(imageView);

        // 右侧文字区域
        LinearLayout textArea = new LinearLayout(this);
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f
        );
        textParams.setMarginStart(dpToPx(16));
        textArea.setLayoutParams(textParams);
        textArea.setOrientation(LinearLayout.VERTICAL);

        // 标题
        TextView tvTitle = new TextView(this);
        tvTitle.setText(poem.getTitle());
        tvTitle.setTextColor(0xFF333333);
        tvTitle.setTextSize(22);
        tvTitle.getPaint().setFakeBoldText(true);
        textArea.addView(tvTitle);

        // 作者+名句
        TextView tvSub = new TextView(this);
        tvSub.setText(poem.getAuthor() + " · " + poem.getFamousLine());
        tvSub.setTextColor(0xFF888888);
        tvSub.setTextSize(14);
        LinearLayout.LayoutParams subMargin = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subMargin.topMargin = dpToPx(6);
        tvSub.setLayoutParams(subMargin);
        textArea.addView(tvSub);

        // 分类标签
        TextView tvTag = new TextView(this);
        tvTag.setText(poem.getCategory());
        tvTag.setTextColor(0xFF4CAF50);
        tvTag.setTextSize(13);
        LinearLayout.LayoutParams tagMargin = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tagMargin.topMargin = dpToPx(8);
        tvTag.setLayoutParams(tagMargin);
        textArea.addView(tvTag);

        // 进入箭头
        ImageView arrowImg = new ImageView(this);
        LinearLayout.LayoutParams arrowParams = new LinearLayout.LayoutParams(dpToPx(24), dpToPx(24));
        arrowImg.setLayoutParams(arrowParams);
        arrowImg.setImageResource(android.R.drawable.ic_media_play);
        arrowImg.setContentDescription("进入");

        card.addView(imageView);
        card.addView(textArea);
        card.addView(arrowImg);

        return card;
    }

    /**
     * dp 转 px
     */
    private int dpToPx(int dp) {
        float density = getResources().getDisplayMetrics().density;
        return (int) (dp * density + 0.5f);
    }

    /**
     * 根据资源名获取 drawable ID
     */
    private int getCoverResourceId(String resName) {
        if (resName == null || resName.isEmpty()) return R.drawable.book_chinese_placeholder;
        try {
            return getResources().getIdentifier(resName, "drawable", getPackageName());
        } catch (Exception e) {
            return R.drawable.book_chinese_placeholder;
        }
    }
}
