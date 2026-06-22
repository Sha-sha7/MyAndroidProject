package com.example.myfristdemo.model;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * 答题记录实体 - 同时支持答题统计 & 错题本
 */
@Entity(tableName = "quiz_records")
public class QuizRecord {

    @PrimaryKey(autoGenerate = true)
    private int id;

    /** 模块ID: listening_dialog / reading_fill 等 */
    @ColumnInfo(name = "mode_id")
    private String modeId;

    /** 关联的诗词 ID */
    @ColumnInfo(name = "poem_id")
    private int poemId;

    /** 题目文本 */
    @ColumnInfo(name = "question_text")
    private String questionText;

    /** 选项列表 (JSON 数组字符串) */
    @ColumnInfo(name = "options")
    private String options;

    /** 正确答案索引 (0-based) */
    @ColumnInfo(name = "correct_index")
    private int correctIndex;

    /** 用户选择的答案索引 (-1 表示未答) */
    @ColumnInfo(name = "user_answer")
    private int userAnswer;

    /** 是否答对 */
    @ColumnInfo(name = "is_correct")
    private boolean isCorrect;

    /** 解析/提示 */
    @ColumnInfo(name = "explanation")
    private String explanation;

    /** 答题时间戳 */
    @ColumnInfo(name = "timestamp")
    private long timestamp;

    /** 是否加入错题本 */
    @ColumnInfo(name = "is_wrong_booked")
    private boolean isWrongBooked;

    // ====== 构造函数 ======
    public QuizRecord() {}

    public QuizRecord(String modeId, int poemId, String questionText,
                      String options, int correctIndex, int userAnswer,
                      boolean isCorrect, String explanation) {
        this.modeId = modeId;
        this.poemId = poemId;
        this.questionText = questionText;
        this.options = options;
        this.correctIndex = correctIndex;
        this.userAnswer = userAnswer;
        this.isCorrect = isCorrect;
        this.explanation = explanation;
        this.timestamp = System.currentTimeMillis();
        this.isWrongBooked = !isCorrect; // 答错的自动入错题本
    }

    // ====== Getter & Setter ======
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getModeId() { return modeId; }
    public void setModeId(String modeId) { this.modeId = modeId; }

    public int getPoemId() { return poemId; }
    public void setPoemId(int poemId) { this.poemId = poemId; }

    public String getQuestionText() { return questionText; }
    public void setQuestionText(String questionText) { this.questionText = questionText; }

    public String getOptions() { return options; }
    public void setOptions(String options) { this.options = options; }

    public int getCorrectIndex() { return correctIndex; }
    public void setCorrectIndex(int correctIndex) { this.correctIndex = correctIndex; }

    public int getUserAnswer() { return userAnswer; }
    public void setUserAnswer(int userAnswer) { this.userAnswer = userAnswer; }

    public boolean isCorrect() { return isCorrect; }
    public void setCorrect(boolean correct) { isCorrect = correct; }

    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    public boolean isWrongBooked() { return isWrongBooked; }
    public void setWrongBooked(boolean wrongBooked) { isWrongBooked = wrongBooked; }
}
