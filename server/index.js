require('dotenv').config();
const express = require('express');
const cors = require('cors');
const path = require('path');
const db = require('./config/db');

// 导入路由
const authRoutes = require('./routes/auth');
const novelRoutes = require('./routes/novels');

const app = express();
const PORT = process.env.PORT || 3000;

// 中间件
app.use(cors());  // 允许跨域
app.use(express.json({ limit: '10mb' }));  // 解析 JSON 请求体
app.use(express.static(path.join(__dirname, 'public')));  // 静态文件
app.use('/covers', express.static(path.join(__dirname, 'covers')));  // 小说封面目录

// 请求日志（开发用）
app.use((req, res, next) => {
    const time = new Date().toLocaleTimeString();
    console.log(`[${time}] ${req.method} ${req.url}`);
    next();
});

// 注册路由
app.use('/api/auth', authRoutes);
app.use('/api/novels', novelRoutes);

// 健康检查接口
app.get('/api/health', (req, res) => {
    res.json({
        code: 200,
        msg: 'Server is running',
        time: new Date().toISOString()
    });
});

// API 根路径
app.get('/api', (req, res) => {
    res.json({
        code: 200,
        msg: 'Welcome to Novel App API',
        endpoints: {
            auth: {
                register: 'POST /api/auth/register',
                login: 'POST /api/auth/login',
                me: 'GET /api/auth/me (需token)'
            },
            novels: {
                list: 'GET /api/novels',
                detail: 'GET /api/novels/:id',
                chapter: 'GET /api/novels/:novelId/chapters/:chapterId',
                favorite: 'POST /api/novels/:id/favorite (需token)',
                favorites: 'GET /api/user/favorites (需token)'
            },
            health: 'GET /api/health'
        }
    });
});

// 临时数据库调试接口
app.get('/api/debug/users', (req, res) => {
    try {
        const users = db.prepare('SELECT id, username, nickname, avatar, email, created_at FROM users').all();
        res.json({ code: 200, data: users });
    } catch (err) {
        console.error('数据库查询错误:', err);
        res.status(500).json({ code: 500, msg: '查询失败' });
    }
});

app.get('/api/debug/novels', (req, res) => {
    try {
        const novels = db.prepare('SELECT id, title, author, category, description, cover_url, status FROM novels').all();
        res.json({ code: 200, data: novels });
    } catch (err) {
        console.error('数据库查询错误:', err);
        res.status(500).json({ code: 500, msg: '查询失败' });
    }
});

// 404 处理 - 必须放在所有路由之后
app.use((req, res) => {
    res.status(404).json({ code: 404, msg: 'API 接口不存在' });
});

// 全局错误处理
app.use((err, req, res, next) => {
    console.error('服务器错误:', err);
    res.status(500).json({ code: 500, msg: '服务器内部错误' });
});

// 启动服务
app.listen(PORT, () => {
    console.log('');
    console.log('=================================');
    console.log(`  Novel App Server running on port ${PORT}`);
    console.log(`  Local: http://localhost:${PORT}`);
    console.log(`  API:   http://localhost:${PORT}/api`);
    console.log('=================================');
    console.log('');

    // 显示数据库信息
    try {
        const userCount = db.prepare('SELECT COUNT(*) as count FROM users').get();
        const novelCount = db.prepare('SELECT COUNT(*) as count FROM novels').get();
        const chapterCount = db.prepare('SELECT COUNT(*) as count FROM chapters').get();
        console.log(`Database ready:`);
        console.log(`  Users: ${userCount.count}, Novels: ${novelCount.count}, Chapters: ${chapterCount.count}`);
        console.log('');
        console.log('Run "npm run dev" to start with auto-restart.');
        console.log('Or call node scripts/seedData.js to insert sample data.');
    } catch (e) {
        console.error('Database check error:', e.message);
    }
});
