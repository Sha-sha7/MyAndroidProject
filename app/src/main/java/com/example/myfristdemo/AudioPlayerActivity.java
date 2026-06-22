package com.example.myfristdemo;

import android.animation.ObjectAnimator;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.bumptech.glide.Glide;
import com.example.myfristdemo.api.ApiClient;
import com.example.myfristdemo.api.TokenManager;
import com.example.myfristdemo.api.model.CommentListData;
import com.example.myfristdemo.api.model.ApiResponse;
import com.example.myfristdemo.data.PoemRepository;
import com.example.myfristdemo.model.Poem;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AudioPlayerActivity extends AppCompatActivity {

    // ====== 音频资源映射表 ======
    private static final String[][] AUDIO_MAP = {
            {"将近酒", "qiangjinjiu"},
            {"江城子", "jiangchengzi"},
            {"山居秋暝", "sanjuqiuming"},
            {"登高", "dneggao"},
            {"一剪梅", "yijianmei"},
            {"饮酒", "yinjiu"}
    };

    // ====== 本地视频资源映射表（_mv 后缀）======
    private static final String[][] VIDEO_MAP = {
            {"将近酒", "qiangjinjiu_mv"},
            {"江城子", "jiangchengzi_mv"},
            {"山居秋暝", "shanjuqiuming_mv"},
            {"登高", "denggao_mv"},
            {"一剪梅", "yijianmei_mv"},
            {"饮酒", "yinjiu_mv"}
    };

    // ====== 抖音视频链接映射表 ======
    private static final String[][] DOUYIN_VIDEO_MAP = {
            {"将近酒", "https://v.douyin.com/rTwnm1_o078/"},     // 人生得意须尽欢
            {"江城子", "https://v.douyin.com/APguBKNS0XQ/"},     // 老夫聊发少年狂
            {"山居秋暝", "https://v.douyin.com/WLraVpUKowo/"},   // 空山新雨后，天气晚来秋
            {"登高", "https://v.douyin.com/SGhjG0f1kZo/"},       // 万里悲秋常作客
            {"一剪梅", "https://v.douyin.com/cPLPOdwzJ6w/"},     // 一种相思，两处闲愁
            {"饮酒", "https://v.douyin.com/iYRan0BdCjY/"}        // 采菊东篱下，悠然见南山
    };

    // ====== 控件引用 ======
    private ImageView ivAlbumCover;
    private TextView tvPoemTitle, tvPoemAuthor;
    private View coverView, detailView;
    private ImageButton btnBackCover;
    private TextView tvDetailTitle, tvDetailAuthor, tvDetailOriginalText;
    private TextView tvDetailAnnotations, tvDetailTranslation, tvDetailAppreciation;
    // Tab 按钮
    private TextView tabPoem, tabDetail;
    // 内容区域
    private ScrollView contentPoem, contentDetail;
    private SeekBar seekBarProgress;
    private TextView tvCurrentTime, tvTotalTime;
    private ImageButton btnPlayPause, btnPrevious, btnNext, btnLoopMode, btnPlaylist, btnFavorite;
    // 评论气泡
    private View btnCommentBubble;
    private TextView tvCommentCount;
    // 视频按钮
    private ImageButton btnVideo;

    // ====== 数据与播放状态 ======
    private List<Poem> poemList;
    private int currentIndex = 0;
    private MediaPlayer mediaPlayer;
    private Handler handler = new Handler(Looper.getMainLooper());
    private Runnable updateProgressRunnable;
    private boolean isPlaying = false;
    private boolean isShowingDetail = false;
    private int currentTab = 0; // 0:诗词Tab  1:详情Tab
    private int loopMode = 0;   // 0:列表循环 1:单曲循环 2:顺序播放
    private ObjectAnimator rotateAnimator;
    private PoemRepository repository;
    private Poem currentPoem;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_audio_player);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.audioPlayerRoot), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        initViews();
        loadData();
        setupClickListeners();
    }

    private void initViews() {
        ivAlbumCover = findViewById(R.id.ivAlbumCover);
        tvPoemTitle = findViewById(R.id.tvPoemTitle);
        tvPoemAuthor = findViewById(R.id.tvPoemAuthor);
        coverView = findViewById(R.id.coverView);
        detailView = findViewById(R.id.detailView);
        btnBackCover = findViewById(R.id.btnBackCover);

        tvDetailTitle = findViewById(R.id.tvDetailTitle);
        tvDetailAuthor = findViewById(R.id.tvDetailAuthor);
        tvDetailOriginalText = findViewById(R.id.tvDetailOriginalText);
        tvDetailAnnotations = findViewById(R.id.tvDetailAnnotations);
        tvDetailTranslation = findViewById(R.id.tvDetailTranslation);
        tvDetailAppreciation = findViewById(R.id.tvDetailAppreciation);

        tabPoem = findViewById(R.id.tabPoem);
        tabDetail = findViewById(R.id.tabDetail);
        contentPoem = findViewById(R.id.contentPoem);
        contentDetail = findViewById(R.id.contentDetail);

        seekBarProgress = findViewById(R.id.seekBarProgress);
        tvCurrentTime = findViewById(R.id.tvCurrentTime);
        tvTotalTime = findViewById(R.id.tvTotalTime);
        btnPlayPause = findViewById(R.id.btnPlayPause);
        btnPrevious = findViewById(R.id.btnPrevious);
        btnNext = findViewById(R.id.btnNext);
        btnLoopMode = findViewById(R.id.btnLoopMode);
        btnPlaylist = findViewById(R.id.btnPlaylist);
        btnFavorite = findViewById(R.id.btnFavorite);
        btnCommentBubble = findViewById(R.id.btnCommentBubble);
        tvCommentCount = findViewById(R.id.tvCommentCount);
        btnVideo = findViewById(R.id.btnVideo);

        // 封面模式的返回按钮 -> finish
        btnBackCover.setOnClickListener(v -> {
            releasePlayer();
            finish();
        });
    }

    private void loadData() {
        repository = new PoemRepository(this);
        poemList = repository.getAllPoems();

        if (poemList == null || poemList.isEmpty()) {
            Toast.makeText(this, "暂无诗词数据", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        String targetTitle = getIntent().getStringExtra("poem_title");
        if (targetTitle != null) {
            for (int i = 0; i < poemList.size(); i++) {
                if (poemList.get(i).getTitle().contains(targetTitle) || targetTitle.contains(poemList.get(i).getTitle())) {
                    currentIndex = i;
                    break;
                }
            }
        }

        loadCurrentPoem();
    }

    private void loadCurrentPoem() {
        currentPoem = poemList.get(currentIndex);

        // 封面信息
        tvPoemTitle.setText(currentPoem.getTitle());
        tvPoemAuthor.setText(currentPoem.getAuthor());

        int coverResId = getCoverResourceId(currentPoem.getCoverResName());
        Glide.with(this)
                .load(coverResId)
                .placeholder(R.drawable.book_chinese_placeholder)
                .error(R.drawable.book_chinese_placeholder)
                .circleCrop()
                .into(ivAlbumCover);

        // 详情视图数据
        tvDetailTitle.setText(currentPoem.getTitle());
        tvDetailAuthor.setText(currentPoem.getAuthor());
        tvDetailOriginalText.setText(currentPoem.getOriginalText());
        tvDetailAnnotations.setText(currentPoem.getAnnotations());
        tvDetailTranslation.setText(currentPoem.getTranslation());
        tvDetailAppreciation.setText(currentPoem.getAppreciation());

        updateFavoriteIcon();
        ((TextView) findViewById(R.id.tvPlayerTitle)).setText("音频集 · " + (currentIndex + 1) + "/" + poemList.size());
        tvCommentCount.setText("💬 0");

        // 音频播放需要登录检查
        if (!TokenManager.isLoggedIn()) {
            promptLoginForFeature("播放音频");
            return;
        }

        playAudio();
    }

    private void playAudio() {
        releasePlayer();

        int rawResId = getAudioResourceId(currentPoem.getTitle());
        if (rawResId == 0) {
            Toast.makeText(this, "未找到音频：" + currentPoem.getTitle(), Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            mediaPlayer = MediaPlayer.create(this, rawResId);
            if (mediaPlayer == null) {
                Toast.makeText(this, "音频加载失败", Toast.LENGTH_SHORT).show();
                return;
            }
            mediaPlayer.setOnCompletionListener(mp -> {
                if (loopMode == 1) {
                    mediaPlayer.seekTo(0);
                    mediaPlayer.start();
                } else {
                    playNext();
                }
            });
            mediaPlayer.start();
            isPlaying = true;
            btnPlayPause.setImageResource(android.R.drawable.ic_media_pause);
            startRotateAnimation();

            int duration = mediaPlayer.getDuration();
            tvTotalTime.setText(formatTime(duration));
            seekBarProgress.setMax(duration);

            startProgressUpdater();
        } catch (Exception e) {
            Toast.makeText(this, "播放出错：" + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void setupClickListeners() {
        btnPlayPause.setOnClickListener(v -> togglePlayPause());
        btnPrevious.setOnClickListener(v -> playPrevious());
        btnNext.setOnClickListener(v -> playNext());

        // 循环模式切换（带图标变化）
        btnLoopMode.setOnClickListener(v -> switchLoopMode());

        btnPlaylist.setOnClickListener(v -> showPlaylistDialog());
        btnFavorite.setOnClickListener(v -> toggleFavorite());

        // 评论气泡按钮
        btnCommentBubble.setOnClickListener(v -> openCommentPage());

        // 视频按钮（跳转抖音播放）
        btnVideo.setOnClickListener(v -> openDouyinVideo());

        // 点击封面 → 进入详情
        coverView.setOnClickListener(v -> showDetailView());

        // 点击详情页任意位置 → 切回封面
        detailView.setOnClickListener(v -> showCoverView());
        // 点击正文内容区域（ScrollView）→ 切回封面
        contentPoem.setOnClickListener(v -> showCoverView());
        contentDetail.setOnClickListener(v -> showCoverView());
        // 点击正文 TextView（ScrollView 内部子 View 消费了点击事件）
        tvDetailOriginalText.setOnClickListener(v -> showCoverView());
        tvDetailAnnotations.setOnClickListener(v -> showCoverView());
        tvDetailTranslation.setOnClickListener(v -> showCoverView());
        tvDetailAppreciation.setOnClickListener(v -> showCoverView());

        // Tab 切换：[诗词] / [详情]
        tabPoem.setOnClickListener(v -> switchToPoemTab());
        tabDetail.setOnClickListener(v -> switchToDetailTab());

        // 进度条拖动
        seekBarProgress.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser && mediaPlayer != null) {
                    mediaPlayer.seekTo(progress);
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
    }

    // ======== 播放控制 ========
    private void togglePlayPause() {
        if (mediaPlayer == null) return;
        if (isPlaying) {
            mediaPlayer.pause();
            isPlaying = false;
            btnPlayPause.setImageResource(android.R.drawable.ic_media_play);
            pauseRotateAnimation();
        } else {
            mediaPlayer.start();
            isPlaying = true;
            btnPlayPause.setImageResource(android.R.drawable.ic_media_pause);
            resumeRotateAnimation();
        }
    }

    private void playPrevious() {
        currentIndex = (currentIndex - 1 + poemList.size()) % poemList.size();
        loadCurrentPoem();
    }

    private void playNext() {
        if (loopMode == 2 && currentIndex >= poemList.size() - 1) return;
        currentIndex = (currentIndex + 1) % poemList.size();
        loadCurrentPoem();
    }

    /**
     * 循环模式切换 + 图标更新
     *   0: 列表循环 → 白色旋转图标
     *   1: 单曲循环 → 绿色旋转图标（高亮）
     *   2: 顺序播放 → 灰色箭头图标
     */
    private void switchLoopMode() {
        loopMode = (loopMode + 1) % 3;
        String[] modeNames = {"列表循环", "单曲循环", "顺序播放"};
        Toast.makeText(this, modeNames[loopMode], Toast.LENGTH_SHORT).show();

        switch (loopMode) {
            case 0:
                // 列表循环 — 白色旋转图标
                btnLoopMode.setImageResource(android.R.drawable.ic_menu_rotate);
                btnLoopMode.setColorFilter(Color.WHITE);
                btnLoopMode.setContentDescription("列表循环");
                break;
            case 1:
                // 单曲循环 — 绿色高亮旋转图标
                btnLoopMode.setImageResource(android.R.drawable.ic_menu_rotate);
                btnLoopMode.setColorFilter(Color.parseColor("#4CAF50"));
                btnLoopMode.setContentDescription("单曲循环");
                break;
            case 2:
                // 顺序播放 — 灰色前进图标
                btnLoopMode.setImageResource(android.R.drawable.ic_media_ff);
                btnLoopMode.setColorFilter(Color.parseColor("#888888"));
                btnLoopMode.setContentDescription("顺序播放");
                break;
        }
    }

    private void showPlaylistDialog() {
        String[] titles = new String[poemList.size()];
        for (int i = 0; i < poemList.size(); i++) {
            titles[i] = (i + 1) + ". " + poemList.get(i).getTitle();
        }
        new AlertDialog.Builder(this)
                .setTitle("播放列表")
                .setItems(titles, (dialog, which) -> {
                    currentIndex = which;
                    loadCurrentPoem();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void toggleFavorite() {
        if (currentPoem == null) return;
        boolean newState = !currentPoem.isFavorite();
        currentPoem.setFavorite(newState);
        repository.update(currentPoem);
        updateFavoriteIcon();
        String msg = newState ? "已添加到收藏" : "已取消收藏";
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    private void updateFavoriteIcon() {
        if (currentPoem == null || btnFavorite == null) return;
        if (currentPoem.isFavorite()) {
            btnFavorite.setImageResource(android.R.drawable.btn_star_big_on);
            btnFavorite.setColorFilter(getColor(android.R.color.holo_orange_dark));
        } else {
            btnFavorite.setImageResource(android.R.drawable.btn_star_big_off);
            btnFavorite.setColorFilter(getColor(android.R.color.darker_gray));
        }
    }

    // ======== 封面 / 详情 视图切换 ========
    private void showDetailView() {
        coverView.setVisibility(View.GONE);
        detailView.setVisibility(View.VISIBLE);
        btnBackCover.setVisibility(View.GONE);
        isShowingDetail = true;
        // 默认显示诗词 Tab
        switchToPoemTab();
    }

    private void showCoverView() {
        detailView.setVisibility(View.GONE);
        coverView.setVisibility(View.VISIBLE);
        btnBackCover.setVisibility(View.VISIBLE);
        isShowingDetail = false;
    }

    // ======== [诗词] / [详情] Tab 切换 ========
    private void switchToPoemTab() {
        if (currentTab == 0) return;
        currentTab = 0;

        // 左边 Tab 选中态（绿色背景，白字）
        tabPoem.setTextColor(Color.WHITE);
        tabPoem.setBackgroundResource(R.drawable.bg_tab_selected_left);
        // 右边 Tab 未选中态（透明背景，灰字）
        tabDetail.setTextColor(Color.parseColor("#AAAAAA"));
        tabDetail.setBackgroundResource(R.drawable.bg_tab_unselected_right);

        contentPoem.setVisibility(View.VISIBLE);
        contentDetail.setVisibility(View.GONE);
    }

    private void switchToDetailTab() {
        if (currentTab == 1) return;
        currentTab = 1;

        // 左边 Tab 未选中态
        tabPoem.setTextColor(Color.parseColor("#AAAAAA"));
        tabPoem.setBackgroundResource(R.drawable.bg_tab_unselected_left);
        // 右边 Tab 选中态
        tabDetail.setTextColor(Color.WHITE);
        tabDetail.setBackgroundResource(R.drawable.bg_tab_selected_right);

        contentPoem.setVisibility(View.GONE);
        contentDetail.setVisibility(View.VISIBLE);
    }

    // ======== 封面旋转动画 ========
    private void startRotateAnimation() {
        stopRotateAnimation();
        rotateAnimator = ObjectAnimator.ofFloat(ivAlbumCover, "rotation", 0f, 360f);
        rotateAnimator.setDuration(20000);
        rotateAnimator.setInterpolator(new LinearInterpolator());
        rotateAnimator.setRepeatCount(ObjectAnimator.INFINITE);
        rotateAnimator.start();
    }

    private void pauseRotateAnimation() {
        if (rotateAnimator != null && rotateAnimator.isRunning()) {
            rotateAnimator.pause();
        }
    }

    private void resumeRotateAnimation() {
        if (rotateAnimator != null) {
            rotateAnimator.resume();
        }
    }

    private void stopRotateAnimation() {
        if (rotateAnimator != null) {
            rotateAnimator.cancel();
            rotateAnimator = null;
            ivAlbumCover.setRotation(0f);
        }
    }

    // ======== 进度更新 ========
    private void startProgressUpdater() {
        updateProgressRunnable = () -> {
            if (mediaPlayer != null && isPlaying) {
                int currentPosition = mediaPlayer.getCurrentPosition();
                seekBarProgress.setProgress(currentPosition);
                tvCurrentTime.setText(formatTime(currentPosition));
                handler.postDelayed(updateProgressRunnable, 500);
            }
        };
        handler.post(updateProgressRunnable);
    }

    // ======== 登录检查 & 评论入口 ========
    private void promptLoginForFeature(String featureName) {
        new AlertDialog.Builder(this)
                .setTitle("需要登录")
                .setMessage(featureName + "需要登录后才能使用哦~")
                .setPositiveButton("去登录", (dialog, which) -> {
                    Intent intent = new Intent(this, MainActivity1.class);
                    startActivityForResult(intent, 1001);
                })
                .setNegativeButton("取消", (dialog, which) -> finish())
                .setCancelable(false)
                .show();
    }

    private void openCommentPage() {
        if (!TokenManager.isLoggedIn()) {
            promptLoginForFeature("查看/发表评论");
            return;
        }
        if (currentPoem == null) return;
        Intent intent = new Intent(this, CommentActivity.class);
        intent.putExtra("poem_title", currentPoem.getTitle());
        intent.putExtra("cover_res_name", currentPoem.getCoverResName());
        startActivityForResult(intent, 2001);
    }

    /**
     * 视频按钮点击 → 弹出选择框：在线观看 / 跳转抖音
     */
    private void openDouyinVideo() {
        if (currentPoem == null) return;

        String poemTitle = currentPoem.getTitle();
        String videoUrl = getDouyinVideoUrl(poemTitle);

        String[] items;
        if (videoUrl != null && !videoUrl.isEmpty()) {
            items = new String[]{"📺 在线观看", "🎵 跳转到抖音播放"};
        } else {
            items = new String[]{"📺 在线观看"};
        }

        new AlertDialog.Builder(this)
                .setTitle("观看「" + poemTitle + "」视频")
                .setItems(items, (dialog, which) -> {
                    if (which == 0) {
                        // 选项1：在线观看（本地/内嵌播放）
                        playLocalVideo(poemTitle);
                    } else {
                        // 选项2：跳转抖音
                        openDouyinUrl(videoUrl);
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    /**
     * 本地视频播放 → 启动 VideoPlayerActivity 全屏播放
     */
    private void playLocalVideo(String poemTitle) {
        int videoResId = getVideoResId(poemTitle);
        if (videoResId == 0) {
            Toast.makeText(this, "暂无本地视频资源，敬请期待~", Toast.LENGTH_SHORT).show();
            return;
        }
        String path = "android.resource://" + getPackageName() + "/raw/" + getVideoRawName(poemTitle);
        Intent intent = new Intent(this, VideoPlayerActivity.class);
        intent.putExtra(VideoPlayerActivity.EXTRA_VIDEO_URI, Uri.parse(path));
        intent.putExtra(VideoPlayerActivity.EXTRA_POEM_TITLE, poemTitle);
        startActivity(intent);
    }

    /**
     * 根据诗词标题查找本地视频 raw 资源 ID（带 _mv 后缀）
     */
    private int getVideoResId(String title) {
        for (String[] entry : VIDEO_MAP) {
            if (title.contains(entry[0]) || entry[0].contains(title)) {
                return getResources().getIdentifier(entry[1], "raw", getPackageName());
            }
        }
        return 0;
    }

    private String getVideoRawName(String title) {
        for (String[] entry : VIDEO_MAP) {
            if (title.contains(entry[0]) || entry[0].contains(title)) {
                return entry[1];
            }
        }
        return "";
    }

    /**
     * 通过系统播放器打开视频
     */
    private void playVideoWithIntent(Uri videoUri) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(videoUri, "video/mp4");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "无法播放视频：" + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 跳转抖音播放对应诗词的视频
     */
    private void openDouyinUrl(String videoUrl) {
        if (videoUrl == null || videoUrl.isEmpty()) {
            Toast.makeText(this, "该诗词暂未配置抖音视频", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(videoUrl));
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "无法打开抖音链接", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 根据诗词标题查找对应的抖音短链接
     */
    private String getDouyinVideoUrl(String title) {
        for (String[] entry : DOUYIN_VIDEO_MAP) {
            if (title.contains(entry[0]) || entry[0].contains(title)) {
                return entry[1];
            }
        }
        return "";
    }

    private void refreshCommentCount() {
        if (currentPoem == null) return;
        Map<String, String> params = new HashMap<>();
        params.put("poem_title", currentPoem.getTitle());
        params.put("page", "1");
        params.put("limit", "1");
        ApiClient.getApiService().getCommentList(params).enqueue(new retrofit2.Callback<ApiResponse<CommentListData>>() {
            @Override
            public void onResponse(retrofit2.Call<ApiResponse<CommentListData>> call, retrofit2.Response<ApiResponse<CommentListData>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    tvCommentCount.setText("💬 " + response.body().getData().getTotal());
                }
            }
            @Override
            public void onFailure(retrofit2.Call<ApiResponse<CommentListData>> call, Throwable t) {}
        });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 1001 && TokenManager.isLoggedIn()) {
            // 登录回来，重新加载当前诗词（开始播放）
            loadCurrentPoem();
        } else if (requestCode == 2001) {
            // 从评论页返回，刷新评论气泡数量
            refreshCommentCount();
        }
    }

    // ======== 工具方法 ========
    private int getAudioResourceId(String title) {
        for (String[] entry : AUDIO_MAP) {
            if (title.contains(entry[0]) || entry[0].contains(title)) {
                int resId = getResources().getIdentifier(entry[1], "raw", getPackageName());
                if (resId > 0) return resId;
            }
        }
        return 0;
    }

    private int getCoverResourceId(String resName) {
        if (resName == null || resName.isEmpty()) return R.drawable.book_chinese_placeholder;
        try {
            return getResources().getIdentifier(resName, "drawable", getPackageName());
        } catch (Exception e) {
            return R.drawable.book_chinese_placeholder;
        }
    }

    private String formatTime(long millis) {
        return String.format("%02d:%02d",
                TimeUnit.MILLISECONDS.toMinutes(millis),
                TimeUnit.MILLISECONDS.toSeconds(millis) -
                        TimeUnit.MINUTES.toSeconds(TimeUnit.MILLISECONDS.toMinutes(millis)));
    }

    private void releasePlayer() {
        handler.removeCallbacksAndMessages(null);
        stopRotateAnimation();
        if (mediaPlayer != null) {
            try { mediaPlayer.stop(); mediaPlayer.release(); } catch (Exception ignored) {}
            mediaPlayer = null;
        }
        isPlaying = false;
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (isPlaying && mediaPlayer != null) {
            mediaPlayer.pause();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isPlaying && mediaPlayer != null) {
            mediaPlayer.start();
            resumeRotateAnimation();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        releasePlayer();
    }
}
