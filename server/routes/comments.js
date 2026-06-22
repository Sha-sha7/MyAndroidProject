const express = require('express');
const router = express.Router();
const { authMiddleware } = require('../middleware/authMiddleware');
const { getComments, createComment, toggleLikeComment } = require('../controllers/commentController');

// 获取评论列表（无需登录）
router.get('/', getComments);

// 发表评论（需登录）
router.post('/', authMiddleware, createComment);

// 点赞/取消点赞评论（需登录）
router.post('/:id/like', authMiddleware, toggleLikeComment);

module.exports = router;
