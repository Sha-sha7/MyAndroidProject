package com.example.myfristdemo;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.example.myfristdemo.data.AppDatabase;
import com.example.myfristdemo.data.PoemDao;
import com.example.myfristdemo.data.QuizRecordDao;
import com.example.myfristdemo.model.Poem;
import com.example.myfristdemo.model.Question;
import com.example.myfristdemo.model.QuestionGenerator;
import com.example.myfristdemo.model.QuizRecord;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;

/**
 * 通用答题页面 - 支持诗词对答 & 词句填空
 *
 * Intent 参数:
 *   EXTRA_MODE_ID   - 模块ID (listening_dialog / reading_fill)
 *   EXTRA_MODE_NAME - 模块显示名 (诗词对答 / 词句填空)
 */
public class QuizActivity extends AppCompatActivity {

    public static final String EXTRA_MODE_ID = "mode_id";
    public static final String EXTRA_MODE_NAME = "mode_name";
    /** 可选：传入 poemId 则只针对这首诗词出题 */
    public static final String EXTRA_POEM_ID = "poem_id";
    private static final char[] OPTION_LABELS = {'A', 'B', 'C', 'D'};

    // ====== UI 控件 ======
    private TextView tvQuizTitle, tvProgress, tvQuestionText, tvQuestionHint, tvExplanation;
    private ProgressBar progressBar;
    private LinearLayout layoutOptions;
    private CardView cardExplanation;
    private Button btnNext, btnFinish;
    private ImageButton btnBack, btnWrongBook;

    // ====== 数据 ======
    private List<Question> questions;
    private int currentIndex = 0;
    private int correctCount = 0;
    private String modeId, modeName;

    // 答题记录（每题的用户选择）
    private int[] userAnswers; // -1 未答, 0-3 已答

    // 当前是否已选择答案
    private boolean answered = false;

    // 数据库
    private PoemDao poemDao;
    private QuizRecordDao quizRecordDao;

    // ====== 选项按钮的引用列表 ======
    private final List<View> optionViews = new ArrayList<>();
    private final List<TextView> optionLabels = new ArrayList<>();
    private final List<TextView> optionTexts = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quiz);

        // 获取参数
        modeId = getIntent().getStringExtra(EXTRA_MODE_ID);
        modeName = getIntent().getStringExtra(EXTRA_MODE_NAME);
        if (modeId == null) modeId = QuestionGenerator.MODE_DIALOG;
        if (modeName == null) modeName = "刷题";

        // 初始化数据库
        AppDatabase db = AppDatabase.getInstance(this);
        poemDao = db.poemDao();
        quizRecordDao = db.quizRecordDao();

        initViews();
        generateQuestions();
        showCurrentQuestion();
    }

    private void initViews() {
        // 顶部栏
        btnBack = findViewById(R.id.btnBack);
        tvQuizTitle = findViewById(R.id.tvQuizTitle);
        tvProgress = findViewById(R.id.tvProgress);
        progressBar = findViewById(R.id.progressBar);

        // 题目区域
        tvQuestionText = findViewById(R.id.tvQuestionText);
        tvQuestionHint = findViewById(R.id.tvQuestionHint);
        layoutOptions = findViewById(R.id.layoutOptions);
        cardExplanation = findViewById(R.id.cardExplanation);
        tvExplanation = findViewById(R.id.tvExplanation);

        // 底部操作栏
        btnNext = findViewById(R.id.btnNext);
        btnFinish = findViewById(R.id.btnFinish);
        btnWrongBook = findViewById(R.id.btnWrongBook);

        // 标题
        tvQuizTitle.setText(modeName);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        // 错题本按钮
        btnWrongBook.setOnClickListener(v -> openWrongBook());

        // 下一题/完成按钮
        btnNext.setOnClickListener(v -> goToNext());
        btnFinish.setOnClickListener(v -> finishQuiz());
    }

    /**
     * 从本地数据库生成题目
     */
    private void generateQuestions() {
        List<Poem> allPoems = poemDao.loadAllPoemsSync();
        if (allPoems == null || allPoems.isEmpty()) {
            Toast.makeText(this, "暂无诗词数据，请先导入", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        // 获取目标诗词ID（可选）
        int targetPoemId = getIntent().getIntExtra(EXTRA_POEM_ID, -1);

        // 将卡片模式映射到实际题型
        String actualMode = mapModeToGenerator(modeId);

        // 单首诗词练习：自动混合多种题型，从全部诗词中生成再过滤目标诗词
        if (targetPoemId > 0 && "poem_practice".equals(modeId)) {
            QuestionGenerator generator = new QuestionGenerator(allPoems);

            // 大批量生成各题型，然后筛选出属于目标诗词的题目
            java.util.List<Question> allGenerated = new java.util.ArrayList<>();
            allGenerated.addAll(generator.generate(QuestionGenerator.MODE_DIALOG, 15));
            allGenerated.addAll(generator.generate(QuestionGenerator.MODE_FILL, 15));
            allGenerated.addAll(generator.generate(QuestionGenerator.MODE_MATCH, 10));
            allGenerated.addAll(generator.generate(QuestionGenerator.MODE_TRANSLATE, 5));

            // 筛选属于目标诗词的题目
            questions = new java.util.ArrayList<>();
            java.util.List<Question> backupQuestions = new java.util.ArrayList<>(); // 兜底用
            for (Question q : allGenerated) {
                if (q.getPoemId() == targetPoemId) {
                    questions.add(q);
                } else {
                    backupQuestions.add(q);
                }
            }

            // 如果目标诗词的题目不足，用其他题目补充
            while (questions.size() < 8 && !backupQuestions.isEmpty()) {
                questions.add(backupQuestions.remove(0));
            }
            // 去重上限10道
            if (questions.size() > 10) {
                questions = questions.subList(0, 10);
            } else {
                questions = new java.util.ArrayList<>(questions);
            }

            if (questions.isEmpty()) {
                Toast.makeText(this, "该诗词内容不足以生成题目", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
        } else {
            QuestionGenerator generator = new QuestionGenerator(allPoems);
            questions = generator.generate(actualMode, QuestionGenerator.QUESTIONS_PER_ROUND);

            if (questions.isEmpty()) {
                Toast.makeText(this, "题目生成失败", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
        }

        if (questions.isEmpty()) {
            Toast.makeText(this, "题目生成失败", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        userAnswers = new int[questions.size()];
        for (int i = 0; i < userAnswers.length; i++) {
            userAnswers[i] = -1; // 初始化为未答
        }
    }

    /**
     * 将卡片 modeId 映射到 QuestionGenerator 实际题型
     * - 诗词听读 → 诗词对答（给上句选下句）
     * - 诗词默写 → 词句填空（诗句挖空选词）
     * - 其他直接透传
     */
    private String mapModeToGenerator(String cardModeId) {
        switch (cardModeId) {
            case "listening_read":
                return QuestionGenerator.MODE_DIALOG;   // 诗词听读 → 对答题
            case "writing_dictation":
                return QuestionGenerator.MODE_FILL;     // 诗词默写 → 填空题
            default:
                return cardModeId;
        }
    }

    /**
     * 显示当前题目
     */
    private void showCurrentQuestion() {
        if (currentIndex >= questions.size()) {
            finishQuiz();
            return;
        }

        Question q = questions.get(currentIndex);
        answered = false;
        btnNext.setEnabled(false);
        btnNext.setVisibility(View.VISIBLE);
        btnFinish.setVisibility(View.GONE);
        cardExplanation.setVisibility(View.GONE);

        // 更新进度
        tvProgress.setText((currentIndex + 1) + "/" + questions.size());
        progressBar.setMax(questions.size() * 100);
        progressBar.setProgress((currentIndex + 1) * 100 / questions.size());

        // 设置题目文本
        tvQuestionText.setText(q.getQuestionText());
        tvQuestionHint.setText(q.getPoemTitle());

        // 构建选项按钮
        buildOptions(q);
    }

    /**
     * 构建4个选项按钮
     */
    private void buildOptions(Question q) {
        layoutOptions.removeAllViews();
        optionViews.clear();
        optionLabels.clear();
        optionTexts.clear();

        LayoutInflater inflater = LayoutInflater.from(this);
        String[] options = q.getOptions();

        for (int i = 0; i < options.length; i++) {
            View optionView = inflater.inflate(R.layout.item_option_button, layoutOptions, false);
            LinearLayout root = optionView.findViewById(R.id.optionRoot);
            TextView labelTv = optionView.findViewById(R.id.tvOptionLabel);
            TextView textTv = optionView.findViewById(R.id.tvOptionText);

            labelTv.setText(String.valueOf(OPTION_LABELS[i]));
            textTv.setText(options[i]);

            final int optIndex = i;
            root.setOnClickListener(v -> onOptionSelected(optIndex));

            layoutOptions.addView(optionView);
            optionViews.add(optionView);
            optionLabels.add(labelTv);
            optionTexts.add(textTv);
        }
    }

    /**
     * 用户选择了某个选项
     */
    private void onOptionSelected(int selectedIdx) {
        if (answered) return; // 已回答则不可再选

        answered = true;
        userAnswers[currentIndex] = selectedIdx;
        Question q = questions.get(currentIndex);
        boolean isCorrect = (selectedIdx == q.getCorrectIndex());

        if (isCorrect) correctCount++;

        // 更新所有选项的视觉状态
        updateOptionUI(q.getCorrectIndex(), selectedIdx, isCorrect);

        // 显示解析
        tvExplanation.setText(q.getExplanation());
        cardExplanation.setVisibility(View.VISIBLE);

        // 保存答题记录
        saveQuizRecord(q, selectedIdx, isCorrect);

        // 启用下一题按钮
        btnNext.setEnabled(true);
        if (currentIndex >= questions.size() - 1) {
            // 最后一题 → 显示完成按钮
            btnNext.setVisibility(View.GONE);
            btnFinish.setVisibility(View.VISIBLE);
        }
    }

    /**
     * 更新选项按钮的视觉状态（正确绿色、错误红色）
     */
    private void updateOptionUI(int correctIdx, int selectedIdx, boolean isCorrect) {
        for (int i = 0; i < optionViews.size(); i++) {
            View cardView = optionViews.get(i);
            TextView labelTv = optionLabels.get(i);
            // cardView 是 CardView，使用 CardView API
            CardView cv = (CardView) cardView;

            if (i == correctIdx) {
                cv.setCardBackgroundColor(Color.parseColor("#F0FDF4"));
                labelTv.setTextColor(Color.parseColor("#16A34A"));
            } else if (i == selectedIdx && !isCorrect) {
                cv.setCardBackgroundColor(Color.parseColor("#FEF2F2"));
                labelTv.setTextColor(Color.parseColor("#DC2626"));
            } else {
                cv.setCardBackgroundColor(Color.parseColor("#FAFAFA"));
                labelTv.setTextColor(Color.parseColor("#9CA3AF"));
            }
        }
    }

    /**
     * 进入下一题
     */
    private void goToNext() {
        currentIndex++;
        if (currentIndex < questions.size()) {
            showCurrentQuestion();
        } else {
            finishQuiz();
        }
    }

    /**
     * 完成答题 → 显示结果
     */
    private void finishQuiz() {
        // 计算得分
        double score = Math.round(correctCount * 100.0 / questions.size());
        String resultText = "🎉 答题完成！\n\n" +
                "正确: " + correctCount + "/" + questions.size() +
                "\n正确率: " + (int)score + "%";

        if (correctCount == questions.size()) {
            resultText += "\n\n太棒了！全部正确！🌟";
        } else if (correctCount >= questions.size() * 0.7) {
            resultText += "\n\n不错！继续加油！💪";
        } else {
            resultText += "\n\n多加练习哦~ 📚";
        }

        // 用 AlertDialog 显示结果
        new android.app.AlertDialog.Builder(this)
                .setTitle("答题结果")
                .setMessage(resultText)
                .setPositiveButton("返回首页", (dialog, which) -> finish())
                .setNeutralButton("查看错题", (dialog, which) -> openWrongBook())
                .setCancelable(false)
                .show();
    }

    /**
     * 保存答题记录到本地数据库
     */
    private void saveQuizRecord(Question q, int userAnswer, boolean isCorrect) {
        try {
            JSONArray optionsJson = new JSONArray(q.getOptions());
            QuizRecord record = new QuizRecord(
                    modeId,
                    q.getPoemId(),
                    q.getQuestionText(),
                    optionsJson.toString(),
                    q.getCorrectIndex(),
                    userAnswer,
                    isCorrect,
                    q.getExplanation()
            );
            quizRecordDao.insert(record);
        } catch (Exception e) {
            // 记录保存失败不阻塞答题流程
        }
    }

    /**
     * 打开错题本页面
     */
    private void openWrongBook() {
        Intent intent = new Intent(this, WrongBookActivity.class);
        intent.putExtra(WrongBookActivity.EXTRA_MODE_ID, modeId);
        intent.putExtra(WrongBookActivity.EXTRA_MODE_NAME, modeName);
        startActivity(intent);
    }
}
