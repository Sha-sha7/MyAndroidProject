const express = require('express');
const router = express.Router();
const { register, login, getCurrentUser, sendEmailCode, updateAvatar, resetPassword } = require('../controllers/authController');
const { authMiddleware } = require('../middleware/authMiddleware');

// 发送邮箱验证码
router.post('/send-email-code', sendEmailCode);

// 注册（需验证码）
router.post('/register', register);

// 登录（支持用户名或邮箱）
router.post('/login', login);

// 获取当前用户信息（需登录）
router.get('/me', authMiddleware, getCurrentUser);

// 上传头像（需登录，multipart/form-data）
router.put('/avatar', authMiddleware, updateAvatar);

// 重置密码（通过邮箱验证码，无需登录）
router.post('/reset-password', resetPassword);

module.exports = router;
