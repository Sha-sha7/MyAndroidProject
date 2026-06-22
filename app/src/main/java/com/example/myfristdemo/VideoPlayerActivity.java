package com.example.myfristdemo;

import android.content.pm.ActivityInfo;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.concurrent.TimeUnit;

/**
 * 全屏视频播放页
 * 从 AudioPlayerActivity 的「📺 在线观看」入口进入
 * 支持播放/暂停、进度拖拽、横竖屏切换
 */
public class VideoPlayerActivity extends AppCompatActivity {

    public static final String EXTRA_VIDEO_URI = "video_uri";
    public static final String EXTRA_POEM_TITLE = "poem_title";

    private VideoView videoView;
    private View touchOverlay;
    private LinearLayout topBar, bottomControls;
    private TextView tvVideoTitle, tvCurrentTime, tvTotalTime;
    private ImageButton btnBack, btnPlayPause, btnFullscreen;
    private SeekBar seekBar;

    private Handler handler = new Handler(Looper.getMainLooper());
    private Runnable hideControlsRunnable;
    private Runnable progressUpdateRunnable;
    private boolean isShowingControls = false;
    private boolean isFullscreen = false;  // true=横屏, false=竖屏

    // 控制栏自动隐藏延迟（毫秒）
    private static final long HIDE_DELAY_MS = 3000;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_video_player);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.videoRoot), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        initViews();
        setupListeners();
        loadAndPlay();
    }

    private void initViews() {
        videoView = findViewById(R.id.videoView);
        touchOverlay = findViewById(R.id.touchOverlay);
        topBar = findViewById(R.id.topBar);
        bottomControls = findViewById(R.id.bottomControls);
        tvVideoTitle = findViewById(R.id.tvVideoTitle);
        btnBack = findViewById(R.id.btnBack);
        btnPlayPause = findViewById(R.id.btnPlayPause);
        btnFullscreen = findViewById(R.id.btnFullscreen);
        seekBar = findViewById(R.id.seekBar);
        tvCurrentTime = findViewById(R.id.tvCurrentTime);
        tvTotalTime = findViewById(R.id.tvTotalTime);

        String title = getIntent().getStringExtra(EXTRA_POEM_TITLE);
        if (title == null) title = "诗词视频";
        tvVideoTitle.setText(title);
    }

    private void setupListeners() {
        // 返回
        btnBack.setOnClickListener(v -> finish());

        // 视频区域点击 → 切换控制栏显隐
        touchOverlay.setOnClickListener(v -> toggleControls());

        // 播放/暂停
        btnPlayPause.setOnClickListener(v -> togglePlayPause());

        // 全屏切换
        btnFullscreen.setOnClickListener(v -> toggleFullscreen());

        // 进度条拖动
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser && videoView.canSeekForward()) {
                    long duration = videoView.getDuration();
                    if (duration > 0) {
                        long pos = duration * progress / 1000;
                        videoView.seekTo((int) pos);
                    }
                }
            }

            @Override public void onStartTrackingTouch(SeekBar seekBar) {
                // 拖动时保持控制栏显示
                cancelHideTimer();
            }

            @Override public void onStopTrackingTouch(SeekBar seekBar) {
                startHideTimer();
            }
        });
    }

    private void loadAndPlay() {
        Uri videoUri = getIntent().getParcelableExtra(EXTRA_VIDEO_URI);
        if (videoUri == null) {
            Toast.makeText(this, "视频资源不存在", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        videoView.setVideoURI(videoUri);

        videoView.setOnPreparedListener(mp -> {
            // 准备好后自动开始播放
            mp.setScreenOnWhilePlaying(true);
            videoView.start();

            // 更新总时长
            int duration = mp.getDuration();
            tvTotalTime.setText(formatTime(duration));

            // 显示控制栏 2 秒后自动隐藏
            showControls();
            startHideTimer();

            // 启动进度更新
            startProgressUpdater();

            // 更新播放图标为暂停态
            btnPlayPause.setImageResource(android.R.drawable.ic_media_pause);
        });

        videoView.setOnCompletionListener(mp -> {
            // 播放结束 → 停在最后一帧，显示播放按钮
            handler.removeCallbacks(progressUpdateRunnable);
            btnPlayPause.setImageResource(android.R.drawable.ic_media_play);
        });

        videoView.setOnErrorListener((mp, what, extra) -> {
            Toast.makeText(this, "视频播放出错", Toast.LENGTH_SHORT).show();
            finish();
            return true;
        });
    }

    // ======== 控制栏显隐 ========
    private void toggleControls() {
        if (isShowingControls) {
            hideControls();
        } else {
            showControls();
        }
    }

    private void showControls() {
        isShowingControls = true;
        topBar.setVisibility(View.VISIBLE);
        bottomControls.setVisibility(View.VISIBLE);
        startHideTimer();
    }

    private void hideControls() {
        isShowingControls = false;
        topBar.setVisibility(View.GONE);
        bottomControls.setVisibility(View.GONE);
        cancelHideTimer();
    }

    private void startHideTimer() {
        cancelHideTimer();
        hideControlsRunnable = () -> hideControls();
        handler.postDelayed(hideControlsRunnable, HIDE_DELAY_MS);
    }

    private void cancelHideTimer() {
        if (hideControlsRunnable != null) {
            handler.removeCallbacks(hideControlsRunnable);
        }
    }

    // ======== 播放控制 ========
    private void togglePlayPause() {
        if (videoView.isPlaying()) {
            videoView.pause();
            btnPlayPause.setImageResource(android.R.drawable.ic_media_play);
        } else {
            videoView.start();
            btnPlayPause.setImageResource(android.R.drawable.ic_media_pause);
            startProgressUpdater();
        }
        startHideTimer();  // 操作后重置自动隐藏计时
    }

    // ======== 横竖屏切换 ========
    private void toggleFullscreen() {
        if (isFullscreen) {
            // 切回竖屏
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
            // 隐藏全屏标志
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);
            btnFullscreen.setImageResource(android.R.drawable.ic_input_add);
        } else {
            // 切到横屏
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
            // 全屏沉浸
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
            btnFullscreen.setImageResource(android.R.drawable.ic_menu_crop);
            hideControls();  // 横屏后自动隐藏控制栏
        }
        isFullscreen = !isFullscreen;
    }

    // ======== 进度更新 ========
    private void startProgressUpdater() {
        progressUpdateRunnable = new Runnable() {
            @Override
            public void run() {
                if (videoView != null) {
                    int currentPos = videoView.getCurrentPosition();
                    int duration = videoView.getDuration();
                    if (duration > 0) {
                        seekBar.setProgress(currentPos * 1000 / duration);
                    }
                    tvCurrentTime.setText(formatTime(currentPos));
                    handler.postDelayed(this, 500);
                }
            }
        };
        handler.post(progressUpdateRunnable);
    }

    // ======== 工具方法 ========
    private String formatTime(long millis) {
        return String.format("%02d:%02d",
                TimeUnit.MILLISECONDS.toMinutes(millis),
                TimeUnit.MILLISECONDS.toSeconds(millis)
                        - TimeUnit.MINUTES.toSeconds(TimeUnit.MILLISECONDS.toMinutes(millis)));
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (videoView != null && videoView.isPlaying()) {
            videoView.pause();
            btnPlayPause.setImageResource(android.R.drawable.ic_media_play);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (videoView != null && !videoView.isPlaying()) {
            videoView.start();
            btnPlayPause.setImageResource(android.R.drawable.ic_media_pause);
            startProgressUpdater();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
        if (videoView != null) {
            videoView.stopPlayback();
        }
    }
}
