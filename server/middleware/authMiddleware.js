const jwt = require('jsonwebtoken');
require('dotenv').config();

const JWT_SECRET = process.env.JWT_SECRET || 'default-secret-key';

/**
 * JWT 认证中间件 - 验证请求头中的 token
 */
function authMiddleware(req, res, next) {
    const authHeader = req.headers.authorization;

    if (!authHeader || !authHeader.startsWith('Bearer ')) {
        return res.status(401).json({
            code: 401,
            msg: '未提供认证令牌'
        });
    }

    const token = authHeader.substring(7);

    try {
        const decoded = jwt.verify(token, JWT_SECRET);
        req.user = decoded;  // 将用户信息挂载到 req 上
        next();
    } catch (err) {
        return res.status(401).json({
            code: 401,
            msg: '令牌无效或已过期'
        });
    }
}

/**
 * 可选认证中间件 - 有 token 就解析，没有也放行
 */
function optionalAuth(req, res, next) {
    const authHeader = req.headers.authorization;

    if (authHeader && authHeader.startsWith('Bearer ')) {
        const token = authHeader.substring(7);
        try {
            const decoded = jwt.verify(token, JWT_SECRET);
            req.user = decoded;
        } catch (err) {
            // token 无效，忽略，继续作为未登录处理
        }
    }
    next();
}

module.exports = { authMiddleware, optionalAuth };
