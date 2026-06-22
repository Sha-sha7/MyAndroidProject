const db = require('../config/db');
const { authMiddleware } = require('../middleware/authMiddleware');

/**
 * 获取某首诗词的评论列表
 * GET /api/comments?poem_title=xxx&page=1&limit=20
 */
function getComments(req, res) {
    try {
        const { poem_title, page = 1, limit = 20 } = req.query;
        if (!poem_title) {
            return res.status(400).json({ code: 400, msg: '缺少诗词标题参数' });
        }

        const offset = (parseInt(page) - 1) * parseInt(limit);

        // 查询评论列表（关联用户信息）
        const comments = db.prepare(`
            SELECT c.id, c.user_id, c.content, c.like_count, c.created_at,
                   u.username, u.nickname, u.avatar
            FROM comments c
            LEFT JOIN users u ON c.user_id = u.id
            WHERE c.poem_title = ?
            ORDER BY c.created_at DESC
            LIMIT ? OFFSET ?
        `).all(poem_title, parseInt(limit), offset);

        // 查询总数
        const countResult = db.prepare('SELECT COUNT(*) as total FROM comments WHERE poem_title = ?').get(poem_title);
        const total = countResult.total;

        // 如果用户已登录，查询当前用户的点赞状态
        let likedCommentIds = [];
        const userId = req.user?.userId;
        if (userId && comments.length > 0) {
            const commentIds = comments.map(c => c.id);
            const placeholders = commentIds.map(() => '?').join(',');
            const likes = db.prepare(
                `SELECT comment_id FROM comment_likes WHERE user_id = ? AND comment_id IN (${placeholders})`
            ).all(userId, ...commentIds);
            likedCommentIds = likes.map(l => l.comment_id);
        }

        // 组装响应数据
        const data = comments.map(c => ({
            id: c.id,
            user: {
                id: c.user_id,
                username: c.username,
                nickname: c.nickname || c.username,
                avatar: c.avatar || ''
            },
            content: c.content,
            like_count: c.like_count || 0,
            is_liked: likedCommentIds.includes(c.id),
            created_at: c.created_at
        }));

        res.json({ code: 200, data: { list: data, total, page: parseInt(page), limit: parseInt(limit) } });
    } catch (err) {
        console.error('获取评论失败:', err);
        res.status(500).json({ code: 500, msg: '获取评论失败' });
    }
}

/**
 * 发表评论（需登录）
 * POST /api/comments
 */
function createComment(req, res) {
    try {
        const userId = req.user.userId;
        const { poem_title, content } = req.body;

        if (!poem_title || !content) {
            return res.status(400).json({ code: 400, msg: '诗词标题和评论内容不能为空' });
        }

        if (content.trim().length === 0) {
            return res.status(400).json({ code: 400, msg: '评论内容不能为空' });
        }

        if (content.length > 500) {
            return res.status(400).json({ code: 400, msg: '评论内容不能超过500字' });
        }

        const result = db.prepare(
            'INSERT INTO comments (user_id, poem_title, content) VALUES (?, ?, ?)'
        ).run(userId, poem_title, content.trim());

        // 查询刚插入的完整评论（含用户信息）
        const comment = db.prepare(`
            SELECT c.id, c.user_id, c.content, c.like_count, c.created_at,
                   u.username, u.nickname, u.avatar
            FROM comments c
            LEFT JOIN users u ON c.user_id = u.id
            WHERE c.id = ?
        `).get(result.lastInsertRowid);

        res.json({
            code: 200,
            msg: '评论成功',
            data: {
                id: comment.id,
                user: {
                    id: comment.user_id,
                    username: comment.username,
                    nickname: comment.nickname || comment.username,
                    avatar: comment.avatar || ''
                },
                content: comment.content,
                like_count: 0,
                is_liked: false,
                created_at: comment.created_at
            }
        });
    } catch (err) {
        console.error('发表评论失败:', err);
        res.status(500).json({ code: 500, msg: '发表评论失败' });
    }
}

/**
 * 点赞/取消点赞评论（需登录）
 * POST /api/comments/:id/like
 */
function toggleLikeComment(req, res) {
    try {
        const userId = req.user.userId;
        const commentId = parseInt(req.params.id);

        // 检查评论是否存在
        const comment = db.prepare('SELECT id FROM comments WHERE id = ?').get(commentId);
        if (!comment) {
            return res.status(404).json({ code: 404, msg: '评论不存在' });
        }

        // 检查是否已点赞
        const existing = db.prepare('SELECT id FROM comment_likes WHERE user_id = ? AND comment_id = ?').get(userId, commentId);

        if (existing) {
            // 取消点赞
            db.prepare('DELETE FROM comment_likes WHERE user_id = ? AND comment_id = ?').run(userId, commentId);
            db.prepare('UPDATE comments SET like_count = MAX(0, like_count - 1) WHERE id = ?').run(commentId);
            res.json({ code: 200, msg: '已取消点赞', data: { is_liked: false } });
        } else {
            // 点赞
            db.prepare('INSERT INTO comment_likes (user_id, comment_id) VALUES (?, ?)').run(userId, commentId);
            db.prepare('UPDATE comments SET like_count = like_count + 1 WHERE id = ?').run(commentId);
            res.json({ code: 200, msg: '点赞成功', data: { is_liked: true } });
        }
    } catch (err) {
        console.error('点赞操作失败:', err);
        res.status(500).json({ code: 500, msg: '点赞操作失败' });
    }
}

module.exports = { getComments, createComment, toggleLikeComment };
