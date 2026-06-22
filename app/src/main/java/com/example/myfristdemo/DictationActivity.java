package com.example.myfristdemo;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myfristdemo.data.AppDatabase;
import com.example.myfristdemo.data.PoemDao;
import com.example.myfristdemo.data.QuizRecordDao;
import com.example.myfristdemo.model.Poem;
import com.example.myfristdemo.model.QuizRecord;

import android.os.Handler;
import android.os.Looper;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * 诗词听写页面 - 听音填空模式
 *
 * 流程：
 * 1. 播放音频（有mp3则播放，无mp3则TTS朗读）
 * 2. 用户在输入框中写出听到的诗句
 * 3. 提交后模糊匹配判断对错
 * 4. 显示正确答案和解析，保存记录
 */
public class DictationActivity extends AppCompatActivity implements TextToSpeech.OnInitListener {

    public static final String EXTRA_MODE_ID = "mode_id";
    public static final String EXTRA_MODE_NAME = "mode_name";
    public static final String MODE_LISTENING = "listening_read";

    // ====== UI 控件 ======
    private TextView tvDictationTitle, tvProgress;
    private ProgressBar progressBar;
    private ImageButton btnBack, btnPlayAudio, btnWrongBook;
    private TextView tvPlayHint, tvTTSHint, tvReplayHint, tvDictationHint;
    private EditText editInput;
    private androidx.cardview.widget.CardView cardResult;
    private TextView tvResultIcon, tvResultLabel, tvCorrectAnswer, tvUserAnswer, tvExplanation;
    private Button btnSubmit, btnNext, btnFinish;

    // ====== 数据 ======
    /** 听写题目内部数据结构 */
    private static class DictationItem {
        Poem poem;              // 关联的诗词
        String targetText;      // 要求用户写出的文本（已清理标点）
        String rawText;         // 原始文本（含标点，用于显示）
        String audioResName;    // 音频资源名（null 则用 TTS）
        int lineIndex;          // 第几行（用于去重 key）

        DictationItem(Poem poem, String targetText, String rawText,
                      String audioResName, int lineIndex) {
            this.poem = poem;
            this.targetText = targetText;
            this.rawText = rawText;
            this.audioResName = audioResName;
            this.lineIndex = lineIndex;
        }
    }

    private List<DictationItem> items = new ArrayList<>();
    private int currentIndex = 0;
    private int correctCount = 0;
    private String modeId, modeName;

    // 当前是否已提交答案
    private boolean submitted = false;

    // 音频相关
    private MediaPlayer mediaPlayer;
    private TextToSpeech tts;
    private boolean ttsReady = false;
    /** TTS 未就绪时的待播文本（排队等待 onInit 后自动播放） */
    private String pendingTTSText = null;

    /** TTS 初始化超时定时器（3秒后如果还没就绪，标记为失败） */
    private final Handler ttsTimeoutHandler = new Handler(Looper.getMainLooper());
    private Runnable ttsTimeoutRunnable;
    private static final long TTS_TIMEOUT_MS = 3000; // 3秒超时
    private boolean ttsInitCalled = false; // onInit 是否已回调过

    // 数据库
    private PoemDao poemDao;
    private QuizRecordDao quizRecordDao;

    private final Random RANDOM = new Random();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dictation);

        modeId = getIntent().getStringExtra(EXTRA_MODE_ID);
        modeName = getIntent().getStringExtra(EXTRA_MODE_NAME);
        if (modeId == null) modeId = MODE_LISTENING;
        if (modeName == null) modeName = "诗词听读";

        // 初始化数据库
        AppDatabase db = AppDatabase.getInstance(this);
        poemDao = db.poemDao();
        quizRecordDao = db.quizRecordDao();

        initViews();
        setupClickListeners();
        initAudio();
        generateQuestions();
        showCurrentItem();
    }

    private void initViews() {
        btnBack = findViewById(R.id.btnBack);
        tvDictationTitle = findViewById(R.id.tvDictationTitle);
        tvProgress = findViewById(R.id.tvProgress);
        progressBar = findViewById(R.id.progressBar);

        btnPlayAudio = findViewById(R.id.btnPlayAudio);
        tvPlayHint = findViewById(R.id.tvPlayHint);
        tvTTSHint = findViewById(R.id.tvTTSHint);
        tvReplayHint = findViewById(R.id.tvReplayHint);
        tvDictationHint = findViewById(R.id.tvDictationHint);

        editInput = findViewById(R.id.editDictationInput);

        cardResult = findViewById(R.id.cardResult);
        tvResultIcon = findViewById(R.id.tvResultIcon);
        tvResultLabel = findViewById(R.id.tvResultLabel);
        tvCorrectAnswer = findViewById(R.id.tvCorrectAnswer);
        tvUserAnswer = findViewById(R.id.tvUserAnswer);
        tvExplanation = findViewById(R.id.tvExplanation);

        btnSubmit = findViewById(R.id.btnSubmit);
        btnNext = findViewById(R.id.btnNext);
        btnFinish = findViewById(R.id.btnFinish);
        btnWrongBook = findViewById(R.id.btnWrongBook);

        tvDictationTitle.setText(modeName);
    }

    private void setupClickListeners() {
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }
        btnPlayAudio.setOnClickListener(v -> playCurrentAudio());
        btnSubmit.setOnClickListener(v -> onSubmit());
        btnNext.setOnClickListener(v -> goToNext());
        btnFinish.setOnClickListener(v -> finishQuiz());
        btnWrongBook.setOnClickListener(v -> openWrongBook());
    }

    // ==================== 音频初始化 ====================

    private void initAudio() {
        ttsInitCalled = false;
        // 启动超时计时器：3秒后如果 onInit 还没成功回调，标记 TTS 不可用
        ttsTimeoutRunnable = () -> {
            if (!ttsInitCalled) {
                ttsReady = false;
                ttsInitCalled = true;
                android.util.Log.w("DictationActivity", "TTS 初始化超时（3秒未回调）");
                // 如果有待播文本，进入文字降级模式
                if (pendingTTSText != null) {
                    pendingTTSText = null;
                    if (currentIndex < items.size()) {
                        showTextFallback(items.get(currentIndex));
                    }
                }
            }
        };
        ttsTimeoutHandler.postDelayed(ttsTimeoutRunnable, TTS_TIMEOUT_MS);

        // 初始化 TTS
        try {
            tts = new TextToSpeech(this, this);
        } catch (Exception e) {
            android.util.Log.e("DictationActivity", "TTS 创建失败", e);
            ttsReady = false;
            ttsInitCalled = true;
        }
    }

    @Override
    public void onInit(int status) {
        // 取消超时计时器（onInit 已回调）
        ttsTimeoutHandler.removeCallbacks(ttsTimeoutRunnable);
        ttsInitCalled = true;

        if (status == TextToSpeech.SUCCESS) {
            int result = tts.setLanguage(Locale.CHINESE);
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                // 中文不支持 → 尝试回退到默认语言
                android.util.Log.w("DictationActivity", "中文TTS不支持(result=" + result + ")，尝试默认语言");
                result = tts.setLanguage(Locale.getDefault());
                ttsReady = (result >= 0); // 只要不是 MISSING/NOT_SUPPORTED 就算可用
            } else {
                ttsReady = true;
            }
            if (ttsReady) {
                tts.setSpeechRate(0.8f);
                android.util.Log.i("DictationActivity", "TTS 初始化成功");
            }
        } else {
            ttsReady = false;
            android.util.Log.e("DictationActivity", "TTS 初始化失败 status=" + status);
        }

        // 如果有待播文本且 TTS 可用，立即播放
        if (ttsReady && pendingTTSText != null && !pendingTTSText.isEmpty()) {
            String text = pendingTTSText;
            pendingTTSText = null;
            doSpeak(text);
        } else if (!ttsReady && pendingTTSText != null) {
            // TTS 不可用，清除待播并进入文字降级模式
            pendingTTSText = null;
            if (currentIndex < items.size()) {
                showTextFallback(items.get(currentIndex));
            }
        }
    }

    /**
     * 实际执行 TTS 朗读
     */
    private void doSpeak(String text) {
        try {
            tvPlayHint.setText("正在语音朗读...");
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null,
                    "dictation_" + System.currentTimeMillis());
        } catch (Exception e) {
            android.util.Log.e("DictationActivity", "TTS speak 失败", e);
            tvPlayHint.setText("播放失败，请重试");
        }
    }

    /**
     * 播放当前题目的音频
     * 有 mp3 → 用 MediaPlayer 播放
     * 无 mp3 且 TTS 可用 → TTS 朗读
     * 无 mp3 且 TTS 不可用 → 展示诗句文字（降级模式）
     */
    private void playCurrentAudio() {
        if (currentIndex >= items.size()) return;

        DictationItem item = items.get(currentIndex);

        // 先停止之前的播放
        stopPlayback();

        if (item.audioResName != null && !item.audioResName.isEmpty()) {
            // 使用真实音频文件
            playMp3(item.audioResName);
        } else if (ttsReady && tts != null) {
            // TTS 可用 → 语音朗读
            doSpeak(item.targetText);
            tvTTSHint.setVisibility(View.VISIBLE);
            tvPlayHint.setText("正在语音朗读...");
        } else {
            // TTS/MP3 都不可用 → 降级：展示诗句文字
            showTextFallback(item);
        }

        tvReplayHint.setVisibility(View.VISIBLE);
    }

    /**
     * 文字降级模式：当没有音频也没有TTS时，在播放区域展示诗句供阅读
     */
    private void showTextFallback(DictationItem item) {
        tvTTSHint.setVisibility(View.GONE);
        tvPlayHint.setText("📖 无音频资源，请阅读下方诗句后默写");

        // 将播放按钮的图标改为"查看"样式，提示用户这是文字模式
        btnPlayAudio.setImageResource(android.R.drawable.ic_menu_agenda);
        btnPlayImageAlpha(0.5f);

        // 用 Toast 提示一次即可（避免每次点击都弹）
        Toast.makeText(this,
                "当前设备无音频资源\n请阅读提示信息完成默写",
                Toast.LENGTH_SHORT).show();
    }

    /** 调整播放按钮透明度 */
    private void btnPlayImageAlpha(float alpha) {
        btnPlayImageAlpha(alpha, false);
    }
    /** 恢复播放按钮正常状态 */
    private void resetPlayButton() {
        btnPlayImageAlpha(1f, true);
    }

    private void btnPlayImageAlpha(float alpha, boolean resetIcon) {
        if (btnPlayAudio == null) return;
        btnPlayAudio.setAlpha(alpha);
        if (resetIcon) {
            btnPlayAudio.setImageResource(android.R.drawable.ic_media_play);
        }
    }

    /**
     * 播放 res/raw 目录下的 mp3 文件
     */
    private void playMp3(String resName) {
        try {
            int resId = getResources().getIdentifier(resName, "raw", getPackageName());
            if (resId != 0) {
                mediaPlayer = MediaPlayer.create(this, resId);
                if (mediaPlayer != null) {
                    mediaPlayer.start();
                    tvPlayHint.setText("正在播放...");
                    mediaPlayer.setOnCompletionListener(mp -> {
                        tvPlayHint.setText("播放完毕，可重复播放");
                    });
                    tvTTSHint.setVisibility(View.GONE);
                } else {
                    // 资源创建失败 → 降级到 TTS 或文字模式
                    if (ttsReady) doSpeak(items.get(currentIndex).targetText);
                    else showTextFallback(items.get(currentIndex));
                }
            } else {
                // 资源不存在
                if (ttsReady) doSpeak(items.get(currentIndex).targetText);
                else showTextFallback(items.get(currentIndex));
            }
        } catch (Exception e) {
            if (ttsReady) doSpeak(items.get(currentIndex).targetText);
            else showTextFallback(items.get(currentIndex));
        }
    }

    /**
     * 使用 TTS 朗读文本
     * 如果 TTS 未就绪，则排队等待 onInit 回调后自动播放（最多等3秒）
     */
    private void playTTS(String text) {
        tvTTSHint.setVisibility(View.VISIBLE);
        if (!ttsReady || tts == null) {
            pendingTTSText = text;
            if (!ttsInitCalled) {
                tvPlayHint.setText("正在加载语音引擎...");
            } else {
                // TTS 已初始化但不可用 → 进入文字降级
                pendingTTSText = null;
                if (currentIndex < items.size()) {
                    showTextFallback(items.get(currentIndex));
                }
            }
            return;
        }
        doSpeak(text);
    }

    /**
     * 停止当前播放
     */
    private void stopPlayback() {
        pendingTTSText = null; // 清空待播队列
        if (mediaPlayer != null) {
            try { mediaPlayer.stop(); } catch (Exception ignored) {}
            try { mediaPlayer.release(); } catch (Exception ignored) {}
            mediaPlayer = null;
        }
        if (tts != null) {
            try { tts.stop(); } catch (Exception ignored) {}
        }
    }

    // ==================== 题目生成 ====================

    /**
     * 从数据库加载诗词，生成听写题目列表
     * 策略：每首诗随机选1-2行作为听写内容
     */
    private void generateQuestions() {
        List<Poem> allPoems = poemDao.loadAllPoemsSync();
        if (allPoems == null || allPoems.isEmpty()) {
            Toast.makeText(this, "暂无诗词数据", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        // 已知的音频资源名 → 对应的诗词标题前缀
        // 根据你现有的 raw 资源: dneggao/jiangchengzi/qiangjinjiu/sanjuqiuming/yijianmei/yinjiu
        String[] knownAudioNames = {"dneggao", "jiangchengzi", "qiangjinjiu",
                "sanjuqiuming", "yijianmei", "yinjiu"};

        List<String> usedKeys = new ArrayList<>();
        int targetCount = 10;

        int attempts = 0;
        while (items.size() < targetCount && attempts < targetCount * 30) {
            attempts++;
            Poem poem = allPoems.get(RANDOM.nextInt(allPoems.size()));
            if (poem.getOriginalText() == null || poem.getOriginalText().isEmpty()) continue;

            String[] lines = splitLines(poem.getOriginalText());
            if (lines.length == 0) continue;

            int lineIdx = RANDOM.nextInt(lines.length);
            String key = poem.getId() + "_" + lineIdx;
            if (usedKeys.contains(key)) continue;
            usedKeys.add(key);

            String cleaned = cleanLine(lines[lineIdx]);
            if (cleaned.length() < 4) continue;

            // 匹配音频资源（简单按标题拼音近似匹配）
            String audioRes = findAudioResource(poem.getTitle(), knownAudioNames);

            items.add(new DictationItem(poem, cleaned, lines[lineIdx], audioRes, lineIdx));
        }
    }

    /**
     * 简单匹配：根据诗词标题查找对应的音频资源名
     * 实际项目中可以给 Poem 加 audioResName 字段精确关联
     */
    private String findAudioResource(String title, String[] knownNames) {
        if (title == null) return null;
        String lowerTitle = title.toLowerCase().replace(" ", "");
        for (String name : knownNames) {
            if (lowerTitle.contains(name) || name.contains(lowerTitle)) {
                return name;
            }
        }
        return null;
    }

    // ==================== UI 展示 ====================

    private void showCurrentItem() {
        if (currentIndex >= items.size()) {
            finishQuiz();
            return;
        }

        submitted = false;
        DictationItem item = items.get(currentIndex);

        // 更新进度
        tvProgress.setText((currentIndex + 1) + "/" + items.size());
        progressBar.setMax(items.size() * 100);
        progressBar.setProgress((currentIndex + 1) * 100 / items.size());

        // 重置输入区域
        editInput.setText("");
        editInput.setEnabled(true);
        cardResult.setVisibility(View.GONE);

        // 重置按钮状态
        btnSubmit.setVisibility(View.VISIBLE);
        btnSubmit.setEnabled(true);
        btnNext.setVisibility(View.GONE);
        btnFinish.setVisibility(View.GONE);

        // 提示文字
        tvReplayHint.setVisibility(View.GONE);
        // 恢复播放按钮状态
        resetPlayButton();
        if (item.audioResName != null && !item.audioResName.isEmpty()) {
            tvPlayHint.setText("点击播放诗词朗诵");
            tvTTSHint.setVisibility(View.GONE);
        } else if (ttsReady) {
            tvPlayHint.setText("点击收听语音朗读");
            tvTTSHint.setVisibility(View.VISIBLE);
        } else {
            tvPlayHint.setText("点击查看诗句内容（无音频）");
            tvTTSHint.setVisibility(View.GONE);
        }

        // 设置提示信息
        tvDictationHint.setText("请仔细聆听，然后写出你听到的诗句内容\n" +
                "(提示：" + item.poem.getTitle() + ")");
    }

    // ==================== 提交判分 ====================

    private void onSubmit() {
        if (submitted) return;

        String userInput = editInput.getText().toString().trim();
        if (userInput.isEmpty()) {
            Toast.makeText(this, "请输入你的答案", Toast.LENGTH_SHORT).show();
            return;
        }

        submitted = true;
        DictationItem item = items.get(currentIndex);

        // 模糊匹配：清理后比较
        String userCleaned = normalizeAnswer(userInput);
        String targetCleaned = item.targetText;

        // 计算相似度
        boolean isCorrect = fuzzyMatch(userCleaned, targetCleaned);
        if (isCorrect) correctCount++;

        // 显示结果
        showResult(isCorrect, item, userInput);

        // 锁定输入
        editInput.setEnabled(false);

        // 保存记录
        saveRecord(item, userInput, isCorrect);

        // 切换按钮
        btnSubmit.setVisibility(View.GONE);
        if (currentIndex >= items.size() - 1) {
            btnFinish.setVisibility(View.VISIBLE);
        } else {
            btnNext.setVisibility(View.VISIBLE);
        }
    }

    /**
     * 模糊匹配判定：去除空格、统一繁简后对比
     * 支持完全匹配 和 包含匹配（用户写了完整句子的一部分也算对）
     */
    private boolean fuzzyMatch(String input, String target) {
        if (input.equals(target)) return true;

        // 去掉所有空白后再比
        String iNoSpace = input.replaceAll("\\s+", "");
        String tNoSpace = target.replaceAll("\\s+", "");
        if (iNoSpace.equals(tNoSpace)) return true;

        // 如果用户输入包含目标文本（或反之），且长度差不超过2字，也算对
        if (iNoSpace.contains(tNoSpace) || tNoSpace.contains(iNoSpace)) {
            int diff = Math.abs(iNoSpace.length() - tNoSpace.length());
            return diff <= 2;
        }

        // 编辑距离阈值：允许错别字（错误率 <= 20%）
        int maxErrors = Math.max(1, target.length() / 5);
        return editDistance(iNoSpace, tNoSpace) <= maxErrors;
    }

    /**
     * 简化的编辑距离算法（Levenshtein distance）
     */
    private int editDistance(String a, String b) {
        int lenA = a.length();
        int lenB = b.length();
        int[][] dp = new int[lenA + 1][lenB + 1];

        for (int i = 0; i <= lenA; i++) dp[i][0] = i;
        for (int j = 0; j <= lenB; j++) dp[0][j] = j;

        for (int i = 1; i <= lenA; i++) {
            for (int j = 1; j <= lenB; j++) {
                int cost = (a.charAt(i - 1) == b.charAt(j - 1)) ? 0 : 1;
                dp[i][j] = Math.min(
                        Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                        dp[i - 1][j - 1] + cost
                );
            }
        }
        return dp[lenA][lenB];
    }

    /**
     * 规范化用户答案
     */
    private String normalizeAnswer(String input) {
        if (input == null) return "";
        return input.trim()
                .replaceAll("[，。；！？、\\s\u201c\u201d\u2018\u2019（）【】《》]+", "")
                .replaceAll("[\u00a0\u3000]", ""); // 不间断空格、全角空格
    }

    /**
     * 显示答题结果卡片
     */
    private void showResult(boolean isCorrect, DictationItem item, String userInput) {
        cardResult.setVisibility(View.VISIBLE);

        if (isCorrect) {
            tvResultIcon.setText("✅");
            tvResultLabel.setText("回答正确！");
            tvResultLabel.setTextColor(Color.parseColor("#16A34A"));
            cardResult.setCardBackgroundColor(Color.parseColor("#F0FDF4"));
        } else {
            tvResultIcon.setText("❌");
            tvResultLabel.setText("回答错误");
            tvResultLabel.setTextColor(Color.parseColor("#DC2626"));
            cardResult.setCardBackgroundColor(Color.parseColor("#FEF2F2"));
        }

        tvCorrectAnswer.setText(item.rawText);
        tvUserAnswer.setText(userInput.isEmpty() ? "(未填写)" : userInput);

        String explanation = "完整诗句：「" + item.targetText + "」\n" +
                "出自《" + item.poem.getTitle() + "》" +
                (item.poem.getAuthor() != null ? " · " + item.poem.getAuthor() : "");
        tvExplanation.setText(explanation);
    }

    private void goToNext() {
        currentIndex++;
        if (currentIndex < items.size()) {
            showCurrentItem();
        } else {
            finishQuiz();
        }
    }

    private void finishQuiz() {
        if (items.isEmpty()) {
            finish();
            return;
        }

        double score = Math.round(correctCount * 100.0 / items.size());
        String resultText = "🎉 听写完成！\n\n" +
                "正确: " + correctCount + "/" + items.size() +
                "\n正确率: " + (int) score + "%";

        if (correctCount == items.size()) {
            resultText += "\n\n太棒了！全部正确！🌟";
        } else if (correctCount >= items.size() * 0.7) {
            resultText += "\n\n不错！继续加油！💪";
        } else {
            resultText += "\n\n多加练习哦~ 📚";
        }

        new android.app.AlertDialog.Builder(this)
                .setTitle("听写结果")
                .setMessage(resultText)
                .setPositiveButton("返回首页", (dialog, which) -> finish())
                .setNeutralButton("查看错题", (dialog, which) -> openWrongBook())
                .setCancelable(false)
                .show();
    }

    /**
     * 保存听写记录到数据库
     */
    private void saveRecord(DictationItem item, String userInput, boolean isCorrect) {
        try {
            QuizRecord record = new QuizRecord(
                    modeId,
                    item.poem.getId(),
                    "听写：「" + item.targetText.substring(0, Math.min(item.targetText.length(), 8)) + "...」",
                    "[\"" + userInput + "\"]",
                    0,   // 填空题没有选项索引
                    isCorrect ? 1 : 0,
                    isCorrect,
                    "正确答案：「" + item.rawText + "」\n出自《" + item.poem.getTitle() + "》"
            );
            quizRecordDao.insert(record);
        } catch (Exception e) {
            // 保存失败不阻塞流程
        }
    }

    private void openWrongBook() {
        Intent intent = new Intent(this, WrongBookActivity.class);
        intent.putExtra(WrongBookActivity.EXTRA_MODE_ID, modeId);
        intent.putExtra(WrongBookActivity.EXTRA_MODE_NAME, modeName);
        startActivity(intent);
    }

    // ==================== 文本工具方法 ====================

    /** 按标点分割诗句为行 */
    private String[] splitLines(String text) {
        if (text == null || text.isEmpty()) return new String[0];
        String normalized = text
                .replace("，", "\n").replace("。", "\n")
                .replace("；", "\n").replace("！", "\n")
                .replace("？", "\n").replace("、", "\n");
        String[] parts = normalized.split("\n");
        List<String> validLines = new ArrayList<>();
        for (String p : parts) {
            String t = p.trim();
            if (!t.isEmpty()) validLines.add(t);
        }
        return validLines.toArray(new String[0]);
    }

    /** 清理单行文本（去除标点和空白） */
    private String cleanLine(String line) {
        if (line == null) return "";
        return line.trim()
                .replaceAll("[，。；！？、\u201c\u201d\u2018\u2019（）【】《》\\s]+", "");
    }

    // ==================== 生命周期管理 ====================

    @Override
    protected void onPause() {
        super.onPause();
        stopPlayback();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // 清理超时定时器
        ttsTimeoutHandler.removeCallbacks(ttsTimeoutRunnable);
        stopPlayback();
        if (tts != null) {
            try { tts.shutdown(); } catch (Exception ignored) {}
            tts = null;
        }
    }
}
