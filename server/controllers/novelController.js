const db = require('../config/db');

/**
 * 获取小说列表
 * GET /api/novels  或  GET /api/novels?category=科幻&page=1&limit=10&sortBy=created_at&order=desc
 */
function getNovelList(req, res) {
    try {
        const { category, page = 1, limit = 20, keyword, sortBy = 'id', order = 'desc' } = req.query;
        const offset = (parseInt(page) - 1) * parseInt(limit);

        // 验证排序字段和顺序，防止SQL注入
        let validSortBy = 'id';
        if(['id', 'created_at', 'title', 'author', 'word_count'].includes(sortBy)) {
            validSortBy = sortBy;
        }

        let validOrder = 'DESC';
        if(order.toLowerCase() === 'asc') {
            validOrder = 'ASC';
        }

        let whereSql = '1=1';
        const params = [];

        if (category && category !== '全部') {
            whereSql += ' AND category = ?';
            params.push(category);
        }

        if (keyword) {
            whereSql +=' AND (title LIKE ? OR author LIKE ?)';
            params.push(`%${keyword}%`, `%${keyword}%`);
        }

        // 查询总数
        const countResult = db.prepare(`SELECT COUNT(*) as total FROM novels WHERE ${whereSql}`).get(...params);
        const total = countResult.total;

        // 查询列表
        let novels = db.prepare(
            `SELECT id, title, author, category, description, cover_url,
                    word_count, chapter_count, status, created_at
             FROM novels WHERE ${whereSql}
             ORDER BY ${validSortBy} ${validOrder} LIMIT ? OFFSET ?`
        ).all(...params, parseInt(limit), offset);

        // 特殊排序：将"蛊真人"排在最前面，"我的小姨"排在最后面
        novels.sort((a, b) => {
            if (a.title === '蛊真人') return -1; // a排在b前面
            if (b.title === '蛊真人') return 1; // b排在a前面
            if (a.title === '我的小姨') return 1; // a排在b后面
            if (b.title === '我的小姨') return -1; // b排在a前面
            // 其他情况下保持原有顺序
            return 0;
        });

        res.json({
            code: 200,
            msg: 'success',
            data: {
                list: novels,
                pagination: {
                    page: parseInt(page),
                    limit: parseInt(limit),
                    total
                }
            }
        });

    } catch (err) {
        console.error('获取小说列表错误:', err);
        res.status(500).json({ code: 500, msg: '服务器内部错误' });
    }
}

/**
 * 获取小说详情（含章节列表）
 * GET /api/novels/:id
 */
function getNovelDetail(req, res) {
    try {
        const novelId = parseInt(req.params.id);

        const novel = db.prepare(
            'SELECT * FROM novels WHERE id = ?'
        ).get(novelId);

        if (!novel) {
            return res.json({ code: 404, msg: '小说不存在' });
        }

        // 查询章节列表
        const chapters = db.prepare(
            'SELECT id, chapter_order, title, word_count FROM chapters WHERE novel_id = ? ORDER BY chapter_order ASC'
        ).all(novelId);

        // 是否被当前用户收藏
        let isFavorited = false;
        if (req.user) {
            const fav = db.prepare(
                'SELECT id FROM favorites WHERE user_id = ? AND novel_id = ?'
            ).get(req.user.userId, novelId);
            isFavorited = !!fav;
        }

        // 阅读进度
        let progress = null;
        if (req.user) {
            progress = db.prepare(
                'SELECT chapter_id, updated_at FROM reading_progress WHERE user_id = ? AND novel_id = ?'
            ).get(req.user.userId, novelId);
        }

        res.json({
            code: 200,
            msg: 'success',
            data: {
                ...novel,
                chapters,
                isFavorited,
                lastReadChapterId: progress ? progress.chapter_id : null
            }
        });

    } catch (err) {
        console.error('获取小说详情错误:', err);
        res.status(500).json({ code: 500, msg: '服务器内部错误' });
    }
}

/**
 * 获取章节内容
 * GET /api/novels/:novelId/chapters/:chapterId
 */
function getChapterContent(req, res) {
    try {
        const { novelId, chapterId } = req.params;

        const chapter = db.prepare(
            'SELECT * FROM chapters WHERE novel_id = ? AND id = ?'
        ).get(parseInt(novelId), parseInt(chapterId));

        if (!chapter) {
            return res.json({ code: 404, msg: '章节不存在' });
        }

        // 获取上一章和下一章
        const prevChapter = db.prepare(
            'SELECT id, title FROM chapters WHERE novel_id = ? AND chapter_order < ? ORDER BY chapter_order DESC LIMIT 1'
        ).get(parseInt(novelId), chapter.chapter_order);

        const nextChapter = db.prepare(
            'SELECT id, title FROM chapters WHERE novel_id = ? AND chapter_order > ? ORDER BY chapter_order ASC LIMIT 1'
        ).get(parseInt(novelId), chapter.chapter_order);

        // 如果用户已登录，更新阅读进度
        if (req.user) {
            db.prepare(`
                INSERT INTO reading_progress (user_id, novel_id, chapter_id)
                VALUES (?, ?, ?)
                ON CONFLICT(user_id, novel_id) DO UPDATE SET chapter_id = ?, updated_at = CURRENT_TIMESTAMP
            `).run(req.user.userId, parseInt(novelId), parseInt(chapterId), parseInt(chapterId));
        }

        res.json({
            code: 200,
            msg: 'success',
            data: {
                ...chapter,
                prevChapter: prevChapter || null,
                nextChapter: nextChapter || null
            }
        });

    } catch (err) {
        console.error('获取章节内容错误:', err);
        res.status(500).json({ code: 500, msg: '服务器内部错误' });
    }
}

/**
 * 收藏/取消收藏小说
 * POST /api/novels/:id/favorite
 * 需要登录
 */
function toggleFavorite(req, res) {
    try {
        const novelId = parseInt(req.params.id);
        const userId = req.user.userId;

        // 检查小说是否存在
        const novel = db.prepare('SELECT id FROM novels WHERE id = ?').get(novelId);
        if (!novel) {
            return res.json({ code: 404, msg: '小说不存在' });
        }

        // 检查是否已收藏
        const existing = db.prepare(
            'SELECT id FROM favorites WHERE user_id = ? AND novel_id = ?'
        ).get(userId, novelId);

        if (existing) {
            // 取消收藏
            db.prepare('DELETE FROM favorites WHERE id = ?').run(existing.id);
            res.json({ code: 200, msg: '已取消收藏', data: { favorited: false } });
        } else {
            // 添加收藏
            db.prepare('INSERT INTO favorites (user_id, novel_id) VALUES (?, ?)').run(userId, novelId);
            res.json({ code: 200, msg: '收藏成功', data: { favorited: true } });
        }

    } catch (err) {
        console.error('收藏操作错误:', err);
        res.status(500).json({ code: 500, msg: '服务器内部错误' });
    }
}

/**
 * 获取用户的收藏列表
 * GET /api/user/favorites
 * 需要登录
 */
function getUserFavorites(req, res) {
    try {
        const favorites = db.prepare(`
            SELECT n.id, n.title, n.author, n.category, n.cover_url,
                   n.word_count, n.status, f.created_at as favorited_at
            FROM favorites f
            JOIN novels n ON f.novel_id = n.id
            WHERE f.user_id = ?
            ORDER BY f.created_at DESC
        `).all(req.user.userId);

        res.json({ code: 200, msg: 'success', data: favorites });

    } catch (err) {
        console.error('获取收藏列表错误:', err);
        res.status(500).json({ code: 500, msg: '服务器内部错误' });
    }
}

module.exports = {
    getNovelList,
    getNovelDetail,
    getChapterContent,
    toggleFavorite,
    getUserFavorites
};
