# 有趣阁 - 古诗词学习 App

## 应用简介

**有趣阁** 是一款古诗词学习 App，融合了**学习、朗读、视听、测试**于一体，让你在轻松愉快的氛围中感受古诗词的魅力。

---

## 核心功能

| 模块 | 功能说明 |
|------|----------|
| 📖 诗词浏览 | 浏览经典古诗词，查看原文、注释、译文、赏析 |
| ⭐ 收藏管理 | 一键收藏喜欢的诗词，随时回顾 |
| 🎧 音频集 | 专业朗诵音频，跟读练发音 |
| 🎬 诗词 MV | 配合意境视频，沉浸式体验（如《登高》《将进酒》等） |
| ✍️ 听写模式 | 听音频填空，检验记忆效果 |
| 📝 在线刷题 | 选择题形式巩固知识，支持专项练习和随机挑战 |
| ❌ 错题本 | 自动收录答错的题目，针对性复习 |
| 💬 评论互动 | 对诗词发表看法，与其他用户交流 |
| 📚 小说阅读 | 内置书架，支持小说在线阅读 |

---

## 如何体验

### 1. 注册/登录
- 支持用户名或邮箱登录
- 忘记密码可通过**邮箱验证码**重置

### 2. 开始学习
- 进入主页 → 选择感兴趣的诗词
- 查看详情页：封面、作者背景、名句、全文解析

### 3. 深度体验
- 点击「**刷题**」→ 答题检测掌握程度
- 点击「**听写**」→ 听音填字训练
- 点击「**音频/视频**」→ 多感官学习

### 4. 复习巩固
- 打开「**错题本**」查看薄弱点
- 查看「**收藏夹**」重温喜爱的作品

### 5. 社区交流
- 在诗词页面发表评论，分享感悟

---

## 推荐学习路径

```
浏览诗词 → 看视频理解意境 → 听音频跟读 → 刷题自测 → 错题复盘
```

---

## 技术栈

- **开发语言**: Java (Android)
- **架构**: MVVM + Room 数据库
- **网络**: Retrofit2 + OkHttp
- **图片加载**: Glide
- **视频播放**: ExoPlayer
- **后端服务**: Node.js + Express

---

## 构建与运行

```bash
# 克隆项目
git clone https://github.com/Sha-sha7/MyAndroidProject.git

# 进入项目目录
cd MyAndroidProject

# 构建 Release APK
gradlew assembleRelease

# APK 输出位置
app/build/outputs/apk/release/app-release.apk
```

---

## 项目结构

```
app/src/main/java/com/example/myfristdemo/
├── activity/          # 页面 Activity
│   ├── MainActivity       # 登录页
│   ├── MainNavActivity    # 主导航页
│   ├── SubjectActivity    # 诗词详情页
│   ├── QuizActivity       # 答题页
│   ├── DictationActivity  # 听写页
│   ├── VideoPlayerActivity # 视频播放页
│   ├── AudioPlayerActivity # 音频播放页
│   ├── WrongBookActivity  # 错题本
│   ├── FavoritesActivity  # 收藏夹
│   └── CommentActivity    # 评论页
├── fragment/          # Fragment 片段
├── api/              # 网络请求层
├── data/             # 本地数据库 (Room)
└── model/            # 数据模型
```

---

## License

MIT License

---

> 让每一首诗都变得有趣 🎉
