package com.example.myfristdemo.fragment;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.myfristdemo.QuizActivity;
import com.example.myfristdemo.R;
import com.example.myfristdemo.WrongBookActivity;
import com.example.myfristdemo.data.AppDatabase;
import com.example.myfristdemo.data.QuizRecordDao;
import com.example.myfristdemo.model.QuestionGenerator;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class QuizFragment extends Fragment {

    private static final String PREFS_NAME = "quiz_signin";
    private static final String KEY_LAST_SIGNIN_DATE = "last_signin_date";
    private static final String KEY_TOTAL_SIGNIN_DAYS = "total_signin_days";
    private static final String KEY_STREAK_DAYS = "streak_days";

    // ====== 控件 ======
    private TextView tvSigninStatus, tvSigninProgress, tvCountdownDays;

    // 听力区
    private TextView tvListeningReadCount, tvListeningDialogCount;

    // 阅读区
    private TextView tvReadingFillCount, tvReadingMatchCount;

    // 写译区
    private TextView tvWritingDictationCount, tvWritingTranslateCount;

    /** 6个模块的预设总量（用于进度显示） */
    private static final int[] LISTENING_TOTAL = {30, 20};
    private static final int[] READING_TOTAL = {50, 40};
    private static final int[] WRITING_TOTAL = {60, 35};

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_quiz, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        initViews(view);
        setupClickListeners();
        updateCountdown();
        loadProgress();
        checkSigninStatus();
    }

    private void initViews(View root) {
        // 签到区域
        tvSigninStatus = root.findViewById(R.id.tvSigninStatus);
        tvSigninProgress = root.findViewById(R.id.tvSigninProgress);
        tvCountdownDays = root.findViewById(R.id.tvCountdownDays);

        // 听力区计数（2个）
        tvListeningReadCount = root.findViewById(R.id.tvListeningReadCount);
        tvListeningDialogCount = root.findViewById(R.id.tvListeningDialogCount);

        // 阅读区计数（2个）
        tvReadingFillCount = root.findViewById(R.id.tvReadingFillCount);
        tvReadingMatchCount = root.findViewById(R.id.tvReadingMatchCount);

        // 写译区计数（2个）
        tvWritingDictationCount = root.findViewById(R.id.tvWritingDictationCount);
        tvWritingTranslateCount = root.findViewById(R.id.tvWritingTranslateCount);
    }

    private void setupClickListeners() {
        if (getView() == null) return;
        View root = getView();

        // 返回按钮隐藏（Fragment中不需要）
        root.findViewById(R.id.btnBack).setVisibility(View.GONE);

        // 答题记录 → 打开错题本
        root.findViewById(R.id.btnHistory).setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), WrongBookActivity.class);
            startActivity(intent);
        });

        // 签到卡片 → 弹出签到/进度弹窗
        root.findViewById(R.id.signinCard).setOnClickListener(v -> showSigninDialog());

        // 倒计时条点击提示
        root.findViewById(R.id.countdownBar).setOnClickListener(v ->
                Toast.makeText(getContext(), "距离高考还有 " +
                        (tvCountdownDays != null ? tvCountdownDays.getText() : "?") + " 天", Toast.LENGTH_SHORT).show());

        // ====== 听力区（2个卡片）======
        root.findViewById(R.id.cardListeningRead).setOnClickListener(v ->
                openQuizMode("listening_read", "诗词听读"));
        root.findViewById(R.id.cardListeningDialog).setOnClickListener(v ->
                openQuizMode("listening_dialog", "诗词对答"));

        // ====== 阅读区（2个卡片）======
        root.findViewById(R.id.cardReadingFill).setOnClickListener(v ->
                openQuizMode("reading_fill", "词句填空"));
        root.findViewById(R.id.cardReadingMatch).setOnClickListener(v ->
                openQuizMode("reading_match", "诗文匹配"));

        // ====== 写译区（2个卡片）======
        root.findViewById(R.id.cardWritingDictation).setOnClickListener(v ->
                openQuizMode("writing_dictation", "诗词默写"));
        root.findViewById(R.id.cardWritingTranslate).setOnClickListener(v ->
                openQuizMode(QuestionGenerator.MODE_TRANSLATE, "诗文释义"));
    }

    /**
     * 签到打卡弹窗：显示连续天数 + 今日/历史做题统计
     */
    private void showSigninDialog() {
        SharedPreferences sp = requireContext().getSharedPreferences(PREFS_NAME, 0);
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        String lastDate = sp.getString(KEY_LAST_SIGNIN_DATE, "");
        boolean isTodaySigned = today.equals(lastDate);
        int streakDays = sp.getInt(KEY_STREAK_DAYS, 0);
        int totalDays = sp.getInt(KEY_TOTAL_SIGNIN_DAYS, 0);

        // 获取今日和历史总答题数
        int todayDone = getTodayQuestionCount();
        int historyTotal = getTotalQuestionCount();

        StringBuilder msg = new StringBuilder();
        msg.append("📅 连续签到：").append(streakDays).append(" 天\n");
        msg.append("🏆 累计签到：").append(totalDays).append(" 天\n\n");

        if (isTodaySigned) {
            msg.append("✅ 今日已打卡\n");
            msg.append("📝 今日完成：").append(todayDone).append(" 题\n");
            msg.append("📊 历史累计：").append(historyTotal).append(" 题\n\n");
            msg.append("继续加油，保持学习节奏！");
        } else {
            msg.append("⏳ 今日尚未打卡\n");
            msg.append("📝 已完成：").append(todayDone).append(" 题\n\n");
            msg.append("点击下方按钮完成今日签到 👇");
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle("📚 每日诗词打卡")
                .setMessage(msg.toString())
                .setCancelable(true);

        if (!isTodaySigned) {
            builder.setPositiveButton("立即打卡", (dialog, which) -> doSignin());
        }
        builder.setNegativeButton("取消", null);
        builder.show();
    }

    /**
     * 执行签到操作，保存到 SharedPreferences
     */
    private void doSignin() {
        SharedPreferences sp = requireContext().getSharedPreferences(PREFS_NAME, 0);
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        String lastDate = sp.getString(KEY_LAST_SIGNIN_DATE, "");

        int streakDays = sp.getInt(KEY_STREAK_DAYS, 0);
        int totalDays = sp.getInt(KEY_TOTAL_SIGNIN_DAYS, 0);

        // 判断是否连续签到（昨天或之前未签过）
        Calendar yesterday = Calendar.getInstance();
        yesterday.add(Calendar.DAY_OF_MONTH, -1);
        String yesterdayStr = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(yesterday.getTime());

        if (yesterdayStr.equals(lastDate)) {
            // 连续签到
            streakDays++;
        } else if (!today.equals(lastDate)) {
            // 断了重新开始
            streakDays = 1;
        } else {
            // 今天已经签过，不重复处理
            return;
        }
        totalDays++;

        sp.edit()
                .putString(KEY_LAST_SIGNIN_DATE, today)
                .putInt(KEY_STREAK_DAYS, streakDays)
                .putInt(KEY_TOTAL_SIGNIN_DAYS, totalDays)
                .apply();

        Toast.makeText(getContext(),
                "🎉 打卡成功！连续 " + streakDays + " 天", Toast.LENGTH_SHORT).show();

        // 更新签到卡显示
        updateSigninUI(streakDays, totalDays);
    }

    /**
     * 检查签到状态并更新 UI 文字
     */
    private void checkSigninStatus() {
        SharedPreferences sp = requireContext().getSharedPreferences(PREFS_NAME, 0);
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        String lastDate = sp.getString(KEY_LAST_SIGNIN_DATE, "");
        int streakDays = sp.getInt(KEY_STREAK_DAYS, 0);
        int totalDays = sp.getInt(KEY_TOTAL_SIGNIN_DAYS, 0);

        updateSigninUI(streakDays, totalDays);

        if (tvSigninStatus != null) {
            if (today.equals(lastDate)) {
                tvSigninStatus.setText("今日已打卡 ✅");
            } else {
                tvSigninStatus.setText("点击签到 📝");
            }
        }
    }

    private void updateSigninUI(int streakDays, int totalDays) {
        if (tvSigninProgress != null) {
            tvSigninProgress.setText("连续 " + streakDays + " 天 · 累计 " + totalDays + " 天");
        }
    }

    private int getTodayQuestionCount() {
        try {
            QuizRecordDao dao = AppDatabase.getInstance(requireContext()).quizRecordDao();
            // 计算今天 00:00:00 和 明天 00:00:00 的毫秒时间戳
            Calendar cal = Calendar.getInstance();
            cal.set(Calendar.HOUR_OF_DAY, 0);
            cal.set(Calendar.MINUTE, 0);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);
            long startOfDay = cal.getTimeInMillis();
            long endOfDay = startOfDay + 24 * 60 * 60 * 1000;
            return dao.getCountByDateRange(startOfDay, endOfDay);
        } catch (Exception e) {
            return 0;
        }
    }

    private int getTotalQuestionCount() {
        try {
            QuizRecordDao dao = AppDatabase.getInstance(requireContext()).quizRecordDao();
            String[] modeIds = {"listening_read", "listening_dialog",
                    "reading_fill", "reading_match",
                    "writing_dictation", QuestionGenerator.MODE_TRANSLATE};
            int total = 0;
            for (String m : modeIds) {
                try { total += dao.getCountByMode(m); } catch (Exception ignored) {}
            }
            return total;
        } catch (Exception e) {
            return 0;
        }
    }

    private void openQuizMode(String modeId, String modeName) {
        // 6个模块全部使用 QuizActivity 选择题模式
        if (QuestionGenerator.MODE_DIALOG.equals(modeId)
                || QuestionGenerator.MODE_FILL.equals(modeId)
                || QuestionGenerator.MODE_MATCH.equals(modeId)
                || QuestionGenerator.MODE_TRANSLATE.equals(modeId)
                || "listening_read".equals(modeId)
                || "writing_dictation".equals(modeId)) {
            Intent intent = new Intent(requireContext(), QuizActivity.class);
            intent.putExtra(QuizActivity.EXTRA_MODE_ID, modeId);
            intent.putExtra(QuizActivity.EXTRA_MODE_NAME, modeName);
            startActivity(intent);
        }
    }

    private void updateCountdown() {
        try {
            Calendar target = Calendar.getInstance();
            target.set(Calendar.YEAR, 2027);
            target.set(Calendar.MONTH, 5);
            target.set(Calendar.DAY_OF_MONTH, 7);
            target.set(Calendar.HOUR_OF_DAY, 0);
            target.set(Calendar.MINUTE, 0);
            target.set(Calendar.SECOND, 0);

            long diffMillis = target.getTimeInMillis() - System.currentTimeMillis();
            int daysLeft = (int) (diffMillis / (1000 * 60 * 60 * 24));
            if (daysLeft > 0 && daysLeft < 9999 && tvCountdownDays != null) {
                tvCountdownDays.setText(String.valueOf(daysLeft));
            }
        } catch (Exception ignored) {}
    }

    private void loadProgress() {
        try {
            QuizRecordDao dao = AppDatabase.getInstance(requireContext()).quizRecordDao();

            // 6个模块的 modeId（与 fragment_quiz.xml 卡片顺序一致）
            String[] modeIds = {
                    "listening_read",      // [0] 诗词听读
                    "listening_dialog",    // [1] 诗词对答
                    "reading_fill",        // [2] 词句填空
                    "reading_match",       // [3] 诗文匹配
                    "writing_dictation",   // [4] 诗词默写
                    QuestionGenerator.MODE_TRANSLATE  // [5] 诗文释义
            };

            int[][] progress = new int[modeIds.length][];
            int totalDone = 0;

            for (int i = 0; i < modeIds.length; i++) {
                try {
                    int done = dao.getCountByMode(modeIds[i]);
                    int total;
                    switch (i) {
                        case 0: total = LISTENING_TOTAL[0]; break;
                        case 1: total = LISTENING_TOTAL[1]; break;
                        case 2: total = READING_TOTAL[0]; break;
                        case 3: total = READING_TOTAL[1]; break;
                        case 4: total = WRITING_TOTAL[0]; break;
                        default: total = WRITING_TOTAL[1]; break;
                    }
                    if (done > total) total = done;
                    progress[i] = new int[]{done, total};
                    totalDone += done;
                } catch (Exception e) {
                    int t;
                    switch (i) {
                        case 0: t = LISTENING_TOTAL[0]; break;
                        case 1: t = LISTENING_TOTAL[1]; break;
                        case 2: t = READING_TOTAL[0]; break;
                        case 3: t = READING_TOTAL[1]; break;
                        case 4: t = WRITING_TOTAL[0]; break;
                        default: t = WRITING_TOTAL[1]; break;
                    }
                    progress[i] = new int[]{0, t};
                }
            }

            // 更新各模块进度 UI
            if (tvListeningReadCount != null)
                tvListeningReadCount.setText(progress[0][0] + "/" + progress[0][1]);
            if (tvListeningDialogCount != null)
                tvListeningDialogCount.setText(progress[1][0] + "/" + progress[1][1]);

            if (tvReadingFillCount != null)
                tvReadingFillCount.setText(progress[2][0] + "/" + progress[2][1]);
            if (tvReadingMatchCount != null)
                tvReadingMatchCount.setText(progress[3][0] + "/" + progress[3][1]);

            if (tvWritingDictationCount != null)
                tvWritingDictationCount.setText(progress[4][0] + "/" + progress[4][1]);
            if (tvWritingTranslateCount != null)
                tvWritingTranslateCount.setText(progress[5][0] + "/" + progress[5][1]);

            // 总进度
            int totalAll = 0;
            for (int[] p : progress) totalAll += Math.max(p[0], p[1]);

            if (totalAll == 0) totalAll = sumAllTotals(); // 兜底

            if (tvSigninProgress != null) {
                // 签到区域显示的是签到信息，这里不覆盖
                // 进度信息在签到弹窗中展示
            }

        } catch (Exception e) {
            // 数据库异常时回退到默认显示
            if (tvListeningReadCount != null) tvListeningReadCount.setText("0/" + LISTENING_TOTAL[0]);
            if (tvListeningDialogCount != null) tvListeningDialogCount.setText("0/" + LISTENING_TOTAL[1]);
            if (tvReadingFillCount != null) tvReadingFillCount.setText("0/" + READING_TOTAL[0]);
            if (tvReadingMatchCount != null) tvReadingMatchCount.setText("0/" + READING_TOTAL[1]);
            if (tvWritingDictationCount != null) tvWritingDictationCount.setText("0/" + WRITING_TOTAL[0]);
            if (tvWritingTranslateCount != null) tvWritingTranslateCount.setText("0/" + WRITING_TOTAL[1]);
        }
    }

    private static int sumAllTotals() {
        int sum = 0;
        for (int t : LISTENING_TOTAL) sum += t;
        for (int t : READING_TOTAL) sum += t;
        for (int t : WRITING_TOTAL) sum += t;
        return sum;
    }
}
