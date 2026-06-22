package com.example.myfristdemo.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * 题目生成器 - 根据本地 Poem 数据自动生成选择题
 *
 * 支持四种题型：
 * 1. 诗词对答 (DIALOG): 给出上句，选择下句
 * 2. 词句填空 (FILL):   诗句挖空，选择正确词语
 * 3. 诗文匹配 (MATCH):   标题/作者/名句 配对选择题
 * 4. 诗文释义 (TRANSLATE):给出诗句/名句，选择正确的释义
 */
public class QuestionGenerator {

    /** 模块常量 */
    public static final String MODE_DIALOG = "listening_dialog";
    public static final String MODE_FILL = "reading_fill";
    public static final String MODE_MATCH = "reading_match";
    public static final String MODE_TRANSLATE = "writing_translate";

    /** 默认每次生成的题目数量 */
    public static final int QUESTIONS_PER_ROUND = 10;

    private static final Random RANDOM = new Random();

    private final List<Poem> poems;
    private final int totalPoems;

    public QuestionGenerator(List<Poem> poems) {
        this.poems = poems != null ? poems : new ArrayList<>();
        this.totalPoems = this.poems.size();
    }

    // ====== 公开方法 ======

    /**
     * 生成指定模式的题目列表（含打乱后的选项和正确的correctIndex）
     */
    public List<Question> generate(String mode, int count) {
        if (totalPoems < 2) return new ArrayList<>();

        switch (mode) {
            case MODE_DIALOG:
                return generateDialogQuestions(count);
            case MODE_FILL:
                return generateFillQuestions(count);
            case MODE_MATCH:
                return generateMatchQuestions(count);
            case MODE_TRANSLATE:
                return generateTranslateQuestions(count);
            default:
                return new ArrayList<>();
        }
    }

    /**
     * 获取该模式可生成的最大题量（用于显示进度）
     */
    public int getMaxCount(String mode) {
        if (poems == null || poems.isEmpty()) return 0;
        switch (mode) {
            case MODE_DIALOG: {
                int dialogTotal = 0;
                for (Poem p : poems) {
                    String[] lines = splitLines(p.getOriginalText());
                    dialogTotal += Math.max(0, lines.length - 1);
                }
                return Math.max(dialogTotal, totalPoems);
            }
            case MODE_FILL: {
                int fillTotal = 0;
                for (Poem p : poems) {
                    fillTotal += countFillableLines(p.getOriginalText());
                }
                return Math.max(fillTotal, totalPoems * 2);
            }
            case MODE_MATCH:
                // 诗文匹配：标题配作者 + 名句配出处，每首诗至少出2题
                return Math.max(totalPoems * 3, 30);
            case MODE_TRANSLATE:
                // 诗文释义：每首诗可出1-2道释义题
                return Math.max(totalPoems * 2, 20);
            default:
                return 0;
        }
    }

    // ====== ① 诗词对答：给出上句 → 选下句 ======

    private List<Question> generateDialogQuestions(int count) {
        List<Question> questions = new ArrayList<>();
        List<String> usedKeys = new ArrayList<>();

        int attempts = 0;
        while (questions.size() < count && attempts < count * 20) {
            attempts++;

            int poemIdx = RANDOM.nextInt(totalPoems);
            Poem poem = poems.get(poemIdx);
            String[] lines = splitLines(poem.getOriginalText());
            if (lines.length < 2) continue;

            // 随机选一行作为上句(不能是最后一行)
            int lineIdx = RANDOM.nextInt(lines.length - 1);

            String key = poemIdx + "_" + lineIdx;
            if (usedKeys.contains(key)) continue;
            usedKeys.add(key);

            String questionLine = cleanLine(lines[lineIdx]);
            String answerLine = cleanLine(lines[lineIdx + 1]);
            if (questionLine.length() < 4 || answerLine.length() < 4) continue;

            // 构造4个选项并打乱
            String[] shuffledOpts = buildShuffledOptions(answerLine, poem, false);
            int correctIdx = findIndex(shuffledOpts, answerLine);

            String qText = "「" + questionLine + "」\n请选择下一句：";
            String explanation = "出自《" + poem.getTitle() + "》" +
                    (poem.getAuthor() != null ? " · " + poem.getAuthor() : "");

            questions.add(new Question(qText, shuffledOpts, correctIdx, explanation,
                    poem.getTitle(), poem.getId()));
        }

        return questions;
    }

    // ====== ② 词句填空：诗句挖空 → 选词填入 ======

    private List<Question> generateFillQuestions(int count) {
        List<Question> questions = new ArrayList<>();
        List<String> usedKeys = new ArrayList<>();

        int attempts = 0;
        while (questions.size() < count && attempts < count * 30) {
            attempts++;

            int poemIdx = RANDOM.nextInt(totalPoems);
            Poem poem = poems.get(poemIdx);
            String[] lines = splitLines(poem.getOriginalText());
            if (lines.length == 0) continue;

            int lineIdx = RANDOM.nextInt(lines.length);
            String cleaned = cleanLine(lines[lineIdx]);
            if (cleaned.length() < 7) continue;

            // 挖空 2-4 个字
            int blankLen = 2 + RANDOM.nextInt(3);
            int maxStart = cleaned.length() - blankLen - 2;
            if (maxStart <= 1) continue;
            int blankStart = 1 + RANDOM.nextInt(maxStart);

            String correctAnswer = cleaned.substring(blankStart, blankStart + blankLen);
            String beforeBlank = cleaned.substring(0, blankStart);
            String afterBlank = cleaned.substring(blankStart + blankLen);

            String key = poemIdx + "_" + lineIdx + "_" + blankStart;
            if (usedKeys.contains(key)) continue;
            usedKeys.add(key);

            // 构造选项
            String[] shuffledOpts = buildShuffledOptions(correctAnswer, poem, true);
            int correctIdx = findIndex(shuffledOpts, correctAnswer);

            String displayLine = beforeBlank + "_____" + afterBlank;
            String qText = "请补全诗句中的空缺处：\n「" + displayLine + "」";
            String explanation = "完整诗句：「" + cleaned + "」\n" +
                    "出自《" + poem.getTitle() + "》" +
                    (poem.getAuthor() != null ? " · " + poem.getAuthor() : "");

            questions.add(new Question(qText, shuffledOpts, correctIdx, explanation,
                    poem.getTitle(), poem.getId()));
        }

        return questions;
    }

    // ====== ③ 诗文匹配：标题/作者/名句 配对选择 ======

    private List<Question> generateMatchQuestions(int count) {
        List<Question> questions = new ArrayList<>();
        List<Integer> usedPoemIds = new ArrayList<>();

        int attempts = 0;
        while (questions.size() < count && attempts < count * 15) {
            attempts++;

            int poemIdx = RANDOM.nextInt(totalPoems);
            Poem poem = poems.get(poemIdx);
            if (poem.getTitle() == null || poem.getTitle().isEmpty()) continue;

            // 避免同首诗连续出题（但允许不同类型）
            if (usedPoemIds.size() > 0 && usedPoemIds.get(usedPoemIds.size() - 1) == poem.getId()) {
                continue;
            }

            int matchType = RANDOM.nextInt(3); // 3种匹配题型

            switch (matchType) {
                case 0:
                    // 类型A: 给标题 → 选作者
                    if (poem.getAuthor() != null && !poem.getAuthor().isEmpty()) {
                        Question q = buildMatchTitleToAuthor(poem);
                        if (q != null) {
                            questions.add(q);
                            usedPoemIds.add(poem.getId());
                        }
                    }
                    break;
                case 1:
                    // 类型B: 给作者 → 选标题
                    if (poem.getAuthor() != null && !poem.getAuthor().isEmpty()) {
                        Question q = buildMatchAuthorToTitle(poem);
                        if (q != null) {
                            questions.add(q);
                            usedPoemIds.add(poem.getId());
                        }
                    }
                    break;
                case 2:
                    // 类型C: 给名句 → 选出处(标题)
                    String famousLine = poem.getFamousLine();
                    if (famousLine == null || famousLine.isEmpty()) {
                        // 没有famousLine就从原文取一句
                        String[] lines = splitLines(poem.getOriginalText());
                        if (lines.length > 0) famousLine = cleanLine(lines[lines.length / 2]);
                    }
                    if (famousLine != null && !famousLine.isEmpty() && famousLine.length() >= 5) {
                        Question q = buildMatchLineToTitle(poem, famousLine);
                        if (q != null) {
                            questions.add(q);
                            usedPoemIds.add(poem.getId());
                        }
                    }
                    break;
            }
        }

        return questions;
    }

    /** 类型A: 「XXX」这首诗的作者是？ */
    private Question buildMatchTitleToAuthor(Poem poem) {
        String correct = poem.getAuthor();
        String[] options = buildShuffledOptionsForString(correct, 3, false);

        int correctIdx = findIndex(options, correct);
        String qText = "「" + poem.getTitle() + "」的作者是？";
        String explanation = "《" + poem.getTitle() + "》是" + poem.getAuthor() + "的作品";

        return new Question(qText, options, correctIdx, explanation, poem.getTitle(), poem.getId());
    }

    /** 类型B: 以下哪首诗是 XXX 的作品？ */
    private Question buildMatchAuthorToTitle(Poem poem) {
        List<String> candidates = new ArrayList<>();
        candidates.add(poem.getTitle());

        for (Poem p : poems) {
            if (p.getId() == poem.getId()) continue;
            if (p.getTitle() != null && !p.getTitle().isEmpty()) {
                candidates.add(p.getTitle());
            }
        }
        Collections.shuffle(candidates);

        while (candidates.size() < 4) {
            candidates.add("静夜思");
        }
        List<String> opts4 = new ArrayList<>(candidates.subList(0, 4));
        Collections.shuffle(opts4);

        String[] options = opts4.toArray(new String[0]);
        int correctIdx = findIndex(options, poem.getTitle());

        String qText = "以下哪首诗是「" + poem.getAuthor() + "」的作品？";
        String explanation = "《" + poem.getTitle() + "》是" + poem.getAuthor() + "的作品";

        return new Question(qText, options, correctIdx, explanation, poem.getTitle(), poem.getId());
    }

    /** 类型C: 名句「XXX」出自哪首诗？ */
    private Question buildMatchLineToTitle(Poem poem, String famousLine) {
        List<String> candidates = new ArrayList<>();
        candidates.add(poem.getTitle());

        for (Poem p : poems) {
            if (p.getId() == poem.getId()) continue;
            if (p.getTitle() != null && !p.getTitle().isEmpty()) {
                candidates.add(p.getTitle());
            }
        }
        Collections.shuffle(candidates);

        while (candidates.size() < 4) {
            candidates.add("春晓");
        }
        List<String> opts4 = new ArrayList<>(candidates.subList(0, 4));
        Collections.shuffle(opts4);

        String[] options = opts4.toArray(new String[0]);
        int correctIdx = findIndex(options, poem.getTitle());

        String displayLine = famousLine.length() > 20
                ? famousLine.substring(0, 18) + "..."
                : famousLine;
        String qText = "名句「" + displayLine + "」出自哪首诗？";
        String explanation = famousLine + "\n出自《" + poem.getTitle() + "》" +
                (poem.getAuthor() != null ? " · " + poem.getAuthor() : "");

        return new Question(qText, options, correctIdx, explanation, poem.getTitle(), poem.getId());
    }

    // ====== ④ 诗文释义：给出诗句 → 选正确释义 ======

    private List<Question> generateTranslateQuestions(int count) {
        List<Question> questions = new ArrayList<>();
        List<Integer> usedPoemIds = new ArrayList<>();

        int attempts = 0;
        while (questions.size() < count && attempts < count * 20) {
            attempts++;

            int poemIdx = RANDOM.nextInt(totalPoems);
            Poem poem = poems.get(poemIdx);

            if (usedPoemIds.contains(poem.getId())) continue;

            // 优先使用名句，其次用正文中间句
            String lineText;
            String[] lines = splitLines(poem.getOriginalText());
            String famousLine = poem.getFamousLine();

            if (famousLine != null && !famousLine.isEmpty() && famousLine.length() >= 5) {
                lineText = cleanLine(famousLine);
            } else if (lines.length > 0) {
                lineText = cleanLine(lines[lines.length / 2]);
            } else {
                continue;
            }
            if (lineText.length() < 5) continue;

            // 根据诗词内容生成释义（简单规则）
            String correctExplanation = generateSimpleTranslation(poem, lineText);
            if (correctExplanation == null || correctExplanation.isEmpty()) continue;

            // 构造干扰选项
            String[] options = buildShuffledOptionsForString(correctExplanation, 3, false);
            int correctIdx = findIndex(options, correctExplanation);

            String displayLine = lineText.length() > 18
                    ? lineText.substring(0, 16) + "..."
                    : lineText;
            String qText = "「" + displayLine + "」这句诗的意思是？";
            String explanation = "「" + lineText + "」\n出自《" + poem.getTitle() + "》" +
                    (poem.getAuthor() != null ? " · " + poem.getAuthor() : "");

            questions.add(new Question(qText, options, correctIdx, explanation,
                    poem.getTitle(), poem.getId()));
            usedPoemIds.add(poem.getId());
        }

        return questions;
    }

    /**
     * 简单生成诗句的释义（基于标题和作者等元信息）
     * 由于没有完整释义数据库，用启发式规则生成合理释义
     */
    private String generateSimpleTranslation(Poem poem, String lineText) {
        String title = poem.getTitle();
        String author = poem.getAuthor();

        // 常见主题关键词与对应释义模板
        String[][] themes = {
                {"月", "描写月亮的景象，寄托思乡或怀人之情"},
                {"春", "描绘春天的美好景色，表达对自然的喜爱"},
                {"秋", "刻画秋天萧瑟的景象，抒发悲凉或感慨"},
                {"花", "借花朵抒发情感，赞美生命或感叹时光"},
                {"酒", "以饮酒为主题，表达豪放或愁绪"},
                {"山", "描绘山水风光，寄情于自然"},
                {"水", "以流水喻时光流逝，感叹人生短暂"},
                {"乡", "表达思乡之情，怀念故乡亲人"},
                {"别", "写离别之景，抒发不舍之情"},
                {"愁", "直接或间接地表达忧愁苦闷"},
                {"梦", "以梦境入诗，虚实结合"},
                {"风", "借风抒情，或描写风的形态"},
                {"雪", "描绘雪景，营造清冷氛围"},
                {"柳", "借柳树象征离别或春天"},
                {"鸟", "以鸟鸣烘托气氛或寄托情感"},
                {"夜", "描写夜景，营造静谧或孤寂之感"},
                {"江", "以江水为背景，抒发胸臆"},
        };

        // 匹配主题
        for (String[] theme : themes) {
            if (title.contains(theme[0]) || lineText.contains(theme[0])) {
                return theme[1];
            }
        }

        // 根据作者风格兜底
        if (author != null) {
            if (author.contains("李") && author.length() <= 3)
                return "表达了诗人豪放飘逸、想象丰富的艺术风格";
            if (author.contains("杜") && author.length() <= 3)
                return "体现了诗人忧国忧民、沉郁顿挫的诗风";
            if (author.contains("白"))
                return "语言平易近人，反映社会现实";
            if (author.contains("苏") || author.contains("辛"))
                return "气势磅礴，意境开阔，展现豁达胸怀";
            if (author.contains("李清照") || author.contains("婉"))
                return "委婉细腻，深情动人，体现婉约之美";
            if (author.contains("王") || author.contains("孟"))
                return "描绘自然山水，充满田园情趣";
        }

        // 完全兜底
        String[] fallbacks = {
                "借景抒情，情景交融，富有艺术感染力",
                "运用比喻手法，生动形象地描绘了事物特征",
                "通过对比手法，突出表达了诗歌主旨",
                "以小见大，从细微处感悟人生哲理",
        };
        return fallbacks[RANDOM.nextInt(fallbacks.length)];
    }

    /**
     * 构造通用字符串选项（用于诗文匹配等非诗句选项场景）
     */
    private String[] buildShuffledOptionsForString(String correct, int distractorCount, boolean isFillMode) {
        List<String> opts = new ArrayList<>();
        opts.add(correct);

        // 从其他诗词中收集干扰
        List<String> distractors = new ArrayList<>();
        for (Poem p : poems) {
            if (p.getId() == poems.get(RANDOM.nextInt(totalPoems)).getId()) continue; // 简单随机排除

            // 尝试获取作者作为干扰项
            String author = p.getAuthor();
            if (author != null && !author.isEmpty() && !author.equals(correct)) {
                distractors.add(author);
            }

            // 尝试获取标题
            String title = p.getTitle();
            if (title != null && !title.isEmpty() && !title.equals(correct)) {
                distractors.add(title);
            }
        }

        // 去重
        List<String> unique = new ArrayList<>();
        for (String d : distractors) {
            if (!unique.contains(d)) unique.add(d);
        }
        Collections.shuffle(unique);

        for (int i = 0; i < Math.min(distractorCount, unique.size()); i++) {
            opts.add(unique.get(i));
        }

        // 兜底
        String[] fallbacks = {"李白", "杜甫", "白居易", "苏轼", "李清照", "王维"};
        while (opts.size() < 4) {
            opts.add(fallbacks[RANDOM.nextInt(fallbacks.length)]);
        }

        // 只保留4个
        while (opts.size() > 4) {
            opts.remove(opts.size() - 1);
        }

        Collections.shuffle(opts);
        return opts.toArray(new String[0]);
    }

    /**
     * 构造打乱后的4个选项数组
     * @param correctAnswer 正确答案
     * @param excludePoem   排除的诗词（避免干扰项来自同一首诗）
     * @param isFillMode    是否为填空模式
     */
    private String[] buildShuffledOptions(String correctAnswer, Poem excludePoem, boolean isFillMode) {
        List<String> opts = new ArrayList<>();
        opts.add(correctAnswer);

        // 收集干扰项
        List<String> candidates = new ArrayList<>();
        for (Poem p : poems) {
            if (p.getId() == excludePoem.getId()) continue;
            String[] lines = splitLines(p.getOriginalText());

            for (String line : lines) {
                String cl = cleanLine(line);

                if (isFillMode) {
                    // 填空模式：提取等长片段
                    if (cl.length() >= correctAnswer.length()) {
                        int maxS = cl.length() - correctAnswer.length();
                        for (int s = 1; s <= maxS; s++) {
                            String frag = cl.substring(s, s + correctAnswer.length());
                            if (!frag.equals(correctAnswer)) candidates.add(frag);
                        }
                    }
                } else {
                    // 对答模式：取整句
                    if (cl.length() >= 5 && !cl.equals(correctAnswer)) {
                        candidates.add(cl);
                    }
                }
            }
        }

        Collections.shuffle(candidates);

        // 取3个干扰项
        for (int i = 0; i < Math.min(3, candidates.size()); i++) {
            opts.add(candidates.get(i));
        }

        // 兜底填充
        while (opts.size() < 4) {
            opts.add(isFillMode ? "风花雪月" : "月落乌啼霜满天");
        }

        Collections.shuffle(opts);
        return opts.toArray(new String[0]);
    }

    /** 在数组中查找目标字符串的位置 */
    private int findIndex(String[] array, String target) {
        for (int i = 0; i < array.length; i++) {
            if (target.equals(array[i])) return i;
        }
        return 0; // 兜底
    }

    // ====== 文本处理工具 ======

    /** 按标点分割诗句为行 */
    private String[] splitLines(String text) {
        if (text == null || text.isEmpty()) return new String[0];

        String normalized = text
                .replace("，", "\n")
                .replace("。", "\n")
                .replace("；", "\n")
                .replace("！", "\n")
                .replace("？", "\n")
                .replace("、", "\n");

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

    /** 统计可出填空题的行数 */
    private int countFillableLines(String text) {
        if (text == null || text.isEmpty()) return 0;
        String[] lines = splitLines(text);
        int count = 0;
        for (String line : lines) {
            if (cleanLine(line).length() >= 7) count++;
        }
        return count;
    }
}
