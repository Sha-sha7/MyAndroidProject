package com.example.myfristdemo.model;

import java.io.Serializable;

/**
 * 题目模型 (内存中使用，不存入数据库)
 */
public class Question implements Serializable {

    private String questionText;      // 题目文本
    private String[] options;          // 选项列表 (4个)
    private int correctIndex;         // 正确答案索引 (0-3)
    private String explanation;       // 解析/提示
    private String poemTitle;         // 关联诗词标题
    private int poemId;               // 关联诗词 ID

    public Question() {}

    public Question(String questionText, String[] options, int correctIndex,
                    String explanation, String poemTitle, int poemId) {
        this.questionText = questionText;
        this.options = options;
        this.correctIndex = correctIndex;
        this.explanation = explanation;
        this.poemTitle = poemTitle;
        this.poemId = poemId;
    }

    // ====== Getter & Setter ======
    public String getQuestionText() { return questionText; }
    public void setQuestionText(String text) { this.questionText = text; }

    public String[] getOptions() { return options; }
    public void setOptions(String[] opts) { this.options = opts; }

    public int getCorrectIndex() { return correctIndex; }
    public void setCorrectIndex(int idx) { this.correctIndex = idx; }

    public String getExplanation() { return explanation; }
    public void setExplanation(String exp) { this.explanation = exp; }

    public String getPoemTitle() { return poemTitle; }
    public void setPoemTitle(String title) { this.poemTitle = title; }

    public int getPoemId() { return poemId; }
    public void setPoemId(int id) { this.poemId = id; }
}
