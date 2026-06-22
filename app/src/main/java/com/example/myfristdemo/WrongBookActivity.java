package com.example.myfristdemo;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myfristdemo.data.AppDatabase;
import com.example.myfristdemo.data.QuizRecordDao;
import com.example.myfristdemo.model.QuizRecord;

import org.json.JSONArray;

import java.util.List;

/**
 * 错题本页面 - 显示用户答错的题目
 *
 * Intent 参数:
 *   EXTRA_MODE_ID   - 模块ID（可选，不传则显示全部错题）
 *   EXTRA_MODE_NAME - 模块名称
 */
public class WrongBookActivity extends AppCompatActivity {

    public static final String EXTRA_MODE_ID = "mode_id";
    public static final String EXTRA_MODE_NAME = "mode_name";

    private static final char[] OPTION_LABELS = {'A', 'B', 'C', 'D'};

    private ImageButton btnBack;
    private TextView tvTitle, tvEmptyHint;
    private LinearLayout layoutList;
    private QuizRecordDao quizRecordDao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_wrong_book);

        String modeId = getIntent().getStringExtra(EXTRA_MODE_ID);
        String modeName = getIntent().getStringExtra(EXTRA_MODE_NAME);

        quizRecordDao = AppDatabase.getInstance(this).quizRecordDao();

        initViews(modeName);
        loadWrongQuestions(modeId);
    }

    private void initViews(String modeName) {
        btnBack = findViewById(R.id.btnBack);
        tvTitle = findViewById(R.id.tvTitle);
        tvEmptyHint = findViewById(R.id.tvEmptyHint);
        layoutList = findViewById(R.id.layoutList);

        if (modeName != null && !modeName.isEmpty()) {
            tvTitle.setText("错题本 - " + modeName);
        }

        btnBack.setOnClickListener(v -> finish());
    }

    /**
     * 加载错题列表
     */
    private void loadWrongQuestions(String modeId) {
        List<QuizRecord> wrongList;
        if (modeId != null && !modeId.isEmpty()) {
            wrongList = quizRecordDao.getWrongByMode(modeId);
        } else {
            wrongList = quizRecordDao.loadAllWrongBookSync();
        }

        if (wrongList == null || wrongList.isEmpty()) {
            tvEmptyHint.setVisibility(View.VISIBLE);
            layoutList.setVisibility(View.GONE);
            return;
        }

        tvEmptyHint.setVisibility(View.GONE);
        layoutList.setVisibility(View.VISIBLE);

        LayoutInflater inflater = LayoutInflater.from(this);
        for (int i = 0; i < wrongList.size(); i++) {
            View itemView = createWrongItemView(inflater, wrongList.get(i), i + 1);
            layoutList.addView(itemView);
        }
    }

    /**
     * 创建单条错目的视图
     */
    private View createWrongItemView(LayoutInflater inflater, QuizRecord record, int index) {
        View view = inflater.inflate(R.layout.item_wrong_question, layoutList, false);

        TextView tvIndex = view.findViewById(R.id.tvIndex);
        TextView tvQuestionText = view.findViewById(R.id.tvQuestion);
        LinearLayout cardUserAnswer = view.findViewById(R.id.cardUserAnswer);
        TextView tvUserAnswer = view.findViewById(R.id.tvUserAnswer);
        LinearLayout cardCorrectAnswer = view.findViewById(R.id.cardCorrectAnswer);
        TextView tvCorrectAnswer = view.findViewById(R.id.tvCorrectAnswer);
        TextView tvExplanation = view.findViewById(R.id.tvExplanation);
        ImageButton btnRemove = view.findViewById(R.id.btnRemove);

        // 序号
        tvIndex.setText(String.valueOf(index));

        // 题目文本
        tvQuestionText.setText(record.getQuestionText());

        // 用户答案（红色）
        try {
            JSONArray optionsArr = new JSONArray(record.getOptions());
            if (record.getUserAnswer() >= 0 && record.getUserAnswer() < optionsArr.length()) {
                tvUserAnswer.setText(OPTION_LABELS[record.getUserAnswer()] + ". " +
                        optionsArr.getString(record.getUserAnswer()));
            } else {
                tvUserAnswer.setText("未作答");
            }
        } catch (Exception e) {
            tvUserAnswer.setText("未知");
        }

        // 正确答案（绿色）
        try {
            JSONArray optionsArr = new JSONArray(record.getOptions());
            if (record.getCorrectIndex() >= 0 && record.getCorrectIndex() < optionsArr.length()) {
                tvCorrectAnswer.setText(OPTION_LABELS[record.getCorrectIndex()] + ". " +
                        optionsArr.getString(record.getCorrectIndex()));
            }
        } catch (Exception e) {
            tvCorrectAnswer.setText("未知");
        }

        // 解析
        tvExplanation.setText(record.getExplanation());

        // 移出错题本按钮
        btnRemove.setOnClickListener(v -> {
            quizRecordDao.removeFromWrongBook(record.getId());
            Toast.makeText(WrongBookActivity.this, "已移出错题本", Toast.LENGTH_SHORT).show();
            // 刷新页面
            recreate();
        });

        return view;
    }
}
