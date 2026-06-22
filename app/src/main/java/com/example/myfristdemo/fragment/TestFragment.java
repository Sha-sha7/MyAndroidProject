package com.example.myfristdemo.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.myfristdemo.R;

/**
 * 测试 Tab - 古诗词答题页面
 * 支持选择题和填空题
 */
public class TestFragment extends Fragment {

    private static final String TYPE_CHOICE = "选择题";
    private static final String TYPE_FILL = "填空题";

    // 题目数据
    private final Question[] questions = {
            new Question(TYPE_CHOICE,
                    "\"春眠不觉晓\"的下一句是？",
                    new String[]{"A. 花落知多少", "B. 处处闻啼鸟", "C. 夜来风雨声", "D. 月落乌啼霜满天"},
                    1),  // B 正确

            new Question(TYPE_CHOICE,
                    "\"床前明月光\"的作者是？",
                    new String[]{"A. 杜甫", "B. 白居易", "C. 李白", "D. 王维"},
                    2),  // C 正确

            new Question(TYPE_FILL,
                    "补全诗句：_____，低头思故乡。",
                    null,
                    -1, "举头望明月"),

            new Question(TYPE_CHOICE,
                    "\"静夜思\"属于哪种诗体？",
                    new String[]{"A. 律诗", "B. 绝句", "C. 词", "D. 曲"},
                    1),  // B 正确

            new Question(TYPE_FILL,
                    "补全诗句：红豆生南国，春来发几枝。愿君多采撷，_____。",
                    null,
                    -1, "此物最相思"),
    };

    private int currentIndex = 0;
    private int score = 0;
    private boolean[] answered = new boolean[5];

    private TextView tvProgress;
    private TextView tvQuestionType;
    private TextView tvQuestionText;
    private RadioGroup rgOptions;
    private RadioButton rbOptionA, rbOptionB, rbOptionC, rbOptionD;
    private EditText etFillBlank;
    private LinearLayout layoutFeedback;
    private ImageView ivFeedbackIcon;
    private TextView tvFeedbackText;
    private Button btnPrev, btnNext;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_test, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        initViews(view);
        loadQuestion(0);

        btnPrev.setOnClickListener(v -> {
            if (currentIndex > 0) {
                currentIndex--;
                loadQuestion(currentIndex);
            }
        });

        btnNext.setOnClickListener(v -> submitAndNext());
    }

    /**
     * 初始化视图引用
     */
    private void initViews(View root) {
        tvProgress = root.findViewById(R.id.tvProgress);
        tvQuestionType = root.findViewById(R.id.tvQuestionType);
        tvQuestionText = root.findViewById(R.id.tvQuestionText);
        rgOptions = root.findViewById(R.id.rgOptions);
        rbOptionA = root.findViewById(R.id.rbOptionA);
        rbOptionB = root.findViewById(R.id.rbOptionB);
        rbOptionC = root.findViewById(R.id.rbOptionC);
        rbOptionD = root.findViewById(R.id.rbOptionD);
        etFillBlank = root.findViewById(R.id.etFillBlank);
        layoutFeedback = root.findViewById(R.id.layoutFeedback);
        ivFeedbackIcon = root.findViewById(R.id.ivFeedbackIcon);
        tvFeedbackText = root.findViewById(R.id.tvFeedbackText);
        btnPrev = root.findViewById(R.id.btnPrev);
        btnNext = root.findViewById(R.id.btnNext);
    }

    /**
     * 加载指定索引的题目
     */
    private void loadQuestion(int index) {
        if (index < 0 || index >= questions.length) return;

        Question q = questions[index];

        // 更新进度
        tvProgress.setText("第 " + (index + 1) + " / " + questions.length + " 题");

        // 题型标签
        tvQuestionType.setText(q.type);

        // 题干
        tvQuestionText.setText(q.text);

        // 重置状态
        layoutFeedback.setVisibility(View.GONE);
        etFillBlank.setText("");
        rgOptions.clearCheck();

        // 根据题型显示不同 UI
        if (TYPE_CHOICE.equals(q.type)) {
            rgOptions.setVisibility(View.VISIBLE);
            etFillBlank.setVisibility(View.GONE);

            rbOptionA.setText(q.options[0]);
            rbOptionB.setText(q.options[1]);
            rbOptionC.setText(q.options.length > 2 ? q.options[2] : "");
            rbOptionD.setText(q.options.length > 3 ? q.options[3] : "");
            rbOptionC.setVisibility(q.options.length > 2 ? View.VISIBLE : View.GONE);
            rbOptionD.setVisibility(q.options.length > 3 ? View.VISIBLE : View.GONE);
        } else {
            rgOptions.setVisibility(View.GONE);
            etFillBlank.setVisibility(View.VISIBLE);
        }

        // 如果已经答过，显示之前的答案
        if (answered[index]) {
            showAnswer(index);
        }

        // 按钮文字
        btnPrev.setEnabled(index > 0);
        btnPrev.setAlpha(index > 0 ? 1f : 0.4f);
        if (index == questions.length - 1) {
            btnNext.setText("提交答卷");
        } else {
            btnNext.setText("下一题");
        }
    }

    /**
     * 提交当前题目并跳转
     */
    private void submitAndNext() {
        Question q = questions[currentIndex];
        boolean correct = false;

        if (TYPE_CHOICE.equals(q.type)) {
            int selectedId = rgOptions.getCheckedRadioButtonId();
            if (selectedId == -1) {
                Toast.makeText(getContext(), "请先选择一个答案", Toast.LENGTH_SHORT).show();
                return;
            }
            int selectedIndex;
            if (selectedId == R.id.rbOptionA) selectedIndex = 0;
            else if (selectedId == R.id.rbOptionB) selectedIndex = 1;
            else if (selectedId == R.id.rbOptionC) selectedIndex = 2;
            else selectedIndex = 3;
            correct = (selectedIndex == q.correctIndex);
        } else {
            String answer = etFillBlank.getText().toString().trim();
            if (answer.isEmpty()) {
                Toast.makeText(getContext(), "请先输入答案", Toast.LENGTH_SHORT).show();
                return;
            }
            correct = answer.contains(q.fillAnswer) || q.fillAnswer.contains(answer);
        }

        answered[currentIndex] = true;
        if (correct && !q.alreadyScored) {
            score++;
            q.alreadyScored = true; // 避免重复计分
        }
        showResult(correct, q);

        // 延迟后跳转或结束
        getView().postDelayed(() -> {
            if (currentIndex < questions.length - 1) {
                currentIndex++;
                loadQuestion(currentIndex);
            } else {
                showFinalScore();
            }
        }, 1200);
    }

    /**
     * 显示之前答过的结果
     */
    private void showAnswer(int index) {
        Question q = questions[index];
        if (TYPE_CHOICE.equals(q.type)) {
            // 恢复选中（简化处理，只标记已回答）
        } else {
            // 填空题不自动回显用户输入
        }
    }

    /**
     * 显示单题对错反馈
     */
    private void showResult(boolean correct, Question q) {
        layoutFeedback.setVisibility(View.VISIBLE);
        if (correct) {
            ivFeedbackIcon.setImageDrawable(ContextCompat.getDrawable(requireContext(), android.R.drawable.checkbox_on_background));
            ivFeedbackIcon.setColorFilter(ContextCompat.getColor(requireContext(), android.R.color.holo_green_dark));
            tvFeedbackText.setText("回答正确！");
            tvFeedbackText.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.holo_green_dark));
        } else {
            ivFeedbackIcon.setImageDrawable(ContextCompat.getDrawable(requireContext(), android.R.drawable.ic_delete));
            ivFeedbackIcon.setColorFilter(ContextCompat.getColor(requireContext(), android.R.color.holo_red_dark));
            String correctStr = TYPE_CHOICE.equals(q.type)
                    ? "正确答案是: " + q.options[q.correctIndex]
                    : "正确答案是: " + q.fillAnswer;
            tvFeedbackText.setText("回答错误！" + correctStr);
            tvFeedbackText.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.holo_red_dark));
        }
    }

    /**
     * 显示最终成绩
     */
    private void showFinalScore() {
        String message = "测验完成！\n\n得分：" + score + " / " + questions.length
                + "\n正确率：" + (score * 100 / questions.length) + "%";
        new android.app.AlertDialog.Builder(requireContext())
                .setTitle("古诗词测验结果")
                .setMessage(message)
                .setPositiveButton("重新测试", (dialog, which) -> {
                    resetQuiz();
                    loadQuestion(0);
                })
                .setNegativeButton("查看错题", (dialog, which) -> {
                    Toast.makeText(getContext(), "错题本功能开发中...", Toast.LENGTH_SHORT).show();
                    resetQuiz();
                    loadQuestion(0);
                })
                .setCancelable(false)
                .show();
    }

    /**
     * 重置测验
     */
    private void resetQuiz() {
        currentIndex = 0;
        score = 0;
        for (int i = 0; i < answered.length; i++) {
            answered[i] = false;
        }
        for (Question q : questions) {
            q.alreadyScored = false;
        }
    }

    // ==================== 数据模型 ====================

    /** 单道题目数据 */
    static class Question {
        String type;           // 选择题 / 填空题
        String text;           // 题干
        String[] options;      // 选项（选择题用）
        int correctIndex;      // 正确选项索引（选择题用）
        String fillAnswer;     // 正确答案（填空题用）
        boolean alreadyScored; // 是否已计分（防重复）

        Question(String type, String text, String[] options, int correctIndex) {
            this.type = type;
            this.text = text;
            this.options = options;
            this.correctIndex = correctIndex;
        }

        Question(String type, String text, String[] options, int correctIndex, String fillAnswer) {
            this.type = type;
            this.text = text;
            this.options = options;
            this.correctIndex = correctIndex;
            this.fillAnswer = fillAnswer;
        }
    }
}
