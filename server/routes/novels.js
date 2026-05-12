const express = require('express');
const router = express.Router();
const {
    getNovelList,
    getNovelDetail,
    getChapterContent,
    toggleFavorite,
    getUserFavorites
} = require('../controllers/novelController');
const { authMiddleware, optionalAuth } = require('../middleware/authMiddleware');

// 小说列表（支持搜索/分类/分页）
router.get('/', optionalAuth, getNovelList);

// 小说详情（含章节列表）
router.get('/:id', optionalAuth, getNovelDetail);

// 章节内容
router.get('/:novelId/chapters/:chapterId', optionalAuth, getChapterContent);

// 收藏/取消收藏（需登录）
router.post('/:id/favorite', authMiddleware, toggleFavorite);

// 用户收藏列表（需登录）
router.get('/user/favorites', authMiddleware, getUserFavorites);

module.exports = router;
