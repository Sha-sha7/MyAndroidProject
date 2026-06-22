package com.example.myfristdemo;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.bumptech.glide.Glide;
import com.example.myfristdemo.data.PoemRepository;
import com.example.myfristdemo.model.Poem;
import com.example.myfristdemo.QuizActivity;

public class SubjectActivity extends AppCompatActivity {

    private Poem currentPoem;
    private ImageButton btnFavorite;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_subject);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.subjectRoot), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // 获取传递过来的诗词名称
        String subjectName = getIntent().getStringExtra("subject_name");

        // 从数据库查找该诗词的完整内容
        PoemRepository repository = new PoemRepository(this);
        currentPoem = repository.findByTitle(subjectName);

        if (currentPoem != null) {
            bindDataToViews(currentPoem);

            // 设置收藏按钮状态和点击事件
            setupFavoriteButton(repository);
        } else {
            // 未找到数据，显示提示
            TextView tvTitle = findViewById(R.id.tvSubjectTitle);
            tvTitle.setText("未找到诗词：" + subjectName);
        }

        // 返回按钮
        Button btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());

        // 音频集按钮 -> 跳转播放器
        findViewById(R.id.btnAudioPlayer).setOnClickListener(v -> {
            if (currentPoem != null) {
                Intent intent = new Intent(this, AudioPlayerActivity.class);
                intent.putExtra("poem_title", currentPoem.getTitle());
                startActivity(intent);
            }
        });

        // 刷题按钮 -> 针对当前诗词出题
        findViewById(R.id.btnReadSelf).setOnClickListener(v -> {
            if (currentPoem != null) {
                Intent intent = new Intent(this, QuizActivity.class);
                intent.putExtra(QuizActivity.EXTRA_MODE_ID, "poem_practice");
                intent.putExtra(QuizActivity.EXTRA_MODE_NAME, currentPoem.getTitle() + " - 专项练习");
                intent.putExtra(QuizActivity.EXTRA_POEM_ID, currentPoem.getId());
                startActivity(intent);
            }
        });
    }

    /**
     * 将诗词实体数据绑定到各个视图控件
     */
    private void bindDataToViews(Poem poem) {
        // 标题栏
        TextView tvTitle = findViewById(R.id.tvSubjectTitle);
        tvTitle.setText(poem.getTitle());

        // 封面图（通过资源名动态加载）
        ImageView ivCover = findViewById(R.id.ivSubjectCover);
        int coverResId = getCoverResourceId(poem.getCoverResName());
        Glide.with(this)
                .load(coverResId)
                .placeholder(R.drawable.book_chinese_placeholder)
                .error(R.drawable.book_chinese_placeholder)
                .override(280, 360)
                .centerCrop()
                .into(ivCover);

        // 诗词标题
        TextView tvName = findViewById(R.id.tvSubjectName);
        tvName.setText(poem.getTitle());

        // 作者信息
        TextView tvAuthorInfo = findViewById(R.id.tvAuthorInfo);
        tvAuthorInfo.setText(poem.getAuthor());

        // 名句简介
        TextView tvDesc = findViewById(R.id.tvSubjectDesc);
        tvDesc.setText(poem.getFamousLine());

        // 原文
        TextView tvOriginalText = findViewById(R.id.tvOriginalText);
        tvOriginalText.setText(poem.getOriginalText());

        // 作者简介
        TextView tvAuthorBio = findViewById(R.id.tvAuthorBio);
        tvAuthorBio.setText(poem.getAuthorBio());

        // 注释
        TextView tvAnnotations = findViewById(R.id.tvAnnotations);
        tvAnnotations.setText(poem.getAnnotations());

        // 译文
        TextView tvTranslation = findViewById(R.id.tvTranslation);
        tvTranslation.setText(poem.getTranslation());

        // 赏析
        TextView tvAppreciation = findViewById(R.id.tvAppreciation);
        tvAppreciation.setText(poem.getAppreciation());
    }

    /**
     * 设置收藏按钮的状态和点击事件
     */
    private void setupFavoriteButton(PoemRepository repository) {
        btnFavorite = findViewById(R.id.btnFavorite);
        updateFavoriteIcon(currentPoem.isFavorite());

        btnFavorite.setOnClickListener(v -> {
            boolean newFavoriteState = !currentPoem.isFavorite();
            currentPoem.setFavorite(newFavoriteState);
            repository.update(currentPoem);

            updateFavoriteIcon(newFavoriteState);

            String msg = newFavoriteState ? "已添加到收藏" : "已取消收藏";
            Toast.makeText(SubjectActivity.this, msg, Toast.LENGTH_SHORT).show();
        });
    }

    /**
     * 更新收藏图标（空心星 / 实心星）
     */
    private void updateFavoriteIcon(boolean isFavorite) {
        if (btnFavorite == null) return;
        if (isFavorite) {
            btnFavorite.setImageResource(android.R.drawable.btn_star_big_on);
            btnFavorite.setColorFilter(getColor(android.R.color.holo_orange_dark));
        } else {
            btnFavorite.setImageResource(android.R.drawable.btn_star_big_off);
            btnFavorite.setColorFilter(getColor(android.R.color.darker_gray));
        }
    }

    /**
     * 根据资源名称获取 drawable 资源 ID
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
