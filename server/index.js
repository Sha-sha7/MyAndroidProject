require('dotenv').config();
const express = require('express');
const http = require('http');
const cors = require('cors');
const path = require('path');
const db = require('./config/db');

// 导入路由
const authRoutes = require('./routes/auth');
const novelRoutes = require('./routes/novels');
const commentRoutes = require('./routes/comments');

const app = express();
const server = http.createServer(app);
const PORT = process.env.PORT || 3000;

// ====== WebSocket 实时评论 ======
const { Server } = require('socket.io');
const io = new Server(server, {
    cors: {
        origin: '*',
        methods: ['GET', 'POST']
    }
});

io.on('connection', (socket) => {
    console.log(`[WS] 用户连接: ${socket.id}`);

    // 加入诗词房间
    socket.on('joinPoemRoom', (poemTitle) => {
        const room = `poem_${poemTitle}`;
        socket.join(room);
        console.log(`[WS] ${socket.id} 加入房间: ${room}`);
    });

    // 离开诗词房间
    socket.on('leavePoemRoom', (poemTitle) => {
        const room = `poem_${poemTitle}`;
        socket.leave(room);
        console.log(`[WS] ${socket.id} 离开房间: ${room}`);
    });

    // 发送实时评论
    socket.on('sendComment', (data) => {
        const { poem_title, content, user_id, username, nickname, avatar } = data;
        if (!poem_title || !content || !user_id) return;

        try {
            const result = db.prepare(
                'INSERT INTO comments (user_id, poem_title, content) VALUES (?, ?, ?)'
            ).run(user_id, poem_title, content.trim());

            const newComment = {
                id: result.lastInsertRowid,
                user: { id: user_id, username, nickname: nickname || username, avatar: avatar || '' },
                content: content.trim(),
                like_count: 0,
                is_liked: false,
                created_at: new Date().toISOString()
            };

            io.to(`poem_${poem_title}`).emit('newComment', newComment);
            console.log(`[WS] 新评论广播到房间 poem_${poem_title}`);
        } catch (err) {
            console.error('[WS] 发送评论失败:', err);
        }
    });

    socket.on('disconnect', () => {
        console.log(`[WS] 用户断开: ${socket.id}`);
    });
});

app.set('io', io);

// 中间件
app.use(cors());
app.use(express.json({ limit: '10mb' }));
app.use(express.static(path.join(__dirname, 'public')));
app.use('/covers', express.static(path.join(__dirname, 'covers')));

// 请求日志
app.use((req, res, next) => {
    const time = new Date().toLocaleTimeString();
    console.log(`[${time}] ${req.method} ${req.url}`);
    next();
});

// 注册路由
app.use('/api/auth', authRoutes);
app.use('/api/novels', novelRoutes);
app.use('/api/comments', commentRoutes);

// 健康检查
app.get('/api/health', (req, res) => {
    res.json({ code: 200, msg: 'Server is running', time: new Date().toISOString() });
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
                me: 'GET /api/auth/me'
            },
            novels: {
                list: 'GET /api/novels',
                detail: 'GET /api/novels/:id',
                chapter: 'GET /api/novels/:novelId/chapters/:chapterId',
                favorite: 'POST /api/novels/:id/favorite',
                favorites: 'GET /api/user/favorites'
            },
            comments: {
                list: 'GET /api/comments?poem_title=xxx&page=&limit=',
                create: 'POST /api/comments (需token)',
                like: 'POST /api/comments/:id/like (需token)'
            },
            health: 'GET /api/health'
        }
    });
});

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

app.get('/api/debug/comments', (req, res) => {
    try {
        const comments = db.prepare(`
            SELECT c.id, c.poem_title, c.content, c.like_count, c.created_at,
                   u.username, u.nickname
            FROM comments c LEFT JOIN users u ON c.user_id = u.id
            ORDER BY c.created_at DESC LIMIT 50
        `).all();
        res.json({ code: 200, data: comments });
    } catch (err) {
        console.error('数据库查询错误:', err);
        res.status(500).json({ code: 500, msg: '查询失败' });
    }
});

// 404
app.use((req, res) => {
    res.status(404).json({ code: 404, msg: 'API 接口不存在' });
});

// 全局错误处理
app.use((err, req, res, next) => {
    console.error('服务器错误:', err);
    res.status(500).json({ code: 500, msg: '服务器内部错误' });
});

// 启动服务（使用 server 以支持 WebSocket）
server.listen(PORT, () => {
    console.log('');
    console.log('=================================');
    console.log(`  Novel App Server running on port ${PORT}`);
    console.log(`  Local: http://localhost:${PORT}`);
    console.log(`  API:   http://localhost:${PORT}/api`);
    console.log(`  WS:    ws://localhost:${PORT}`);
    console.log('=================================');
    console.log('');

    try {
        const userCount = db.prepare('SELECT COUNT(*) as count FROM users').get();
        const novelCount = db.prepare('SELECT COUNT(*) as count FROM novels').get();
        const chapterCount = db.prepare('SELECT COUNT(*) as count FROM chapters').get();
        const commentCount = db.prepare('SELECT COUNT(*) as count FROM comments').get();
        console.log('Database ready:');
        console.log(`  Users: ${userCount.count}, Novels: ${novelCount.count}, Chapters: ${chapterCount.count}, Comments: ${commentCount.count}`);
        console.log('');
        console.log('Run "npm run dev" to start with auto-restart.');
    } catch (e) {
        console.error('Database check error:', e.message);
    }
});
