const nodemailer = require('nodemailer');
require('dotenv').config();

// 创建SMTP传输器
const transporter = nodemailer.createTransport({
    host: process.env.SMTP_HOST || 'smtp.qq.com',
    port: parseInt(process.env.SMTP_PORT || '587'),
    secure: false, // 587端口用TLS（STARTTLS），465才用SSL
    auth: {
        user: process.env.SMTP_USER,
        pass: process.env.SMTP_PASS
    }
});

/**
 * 发送邮箱验证码
 * @param {string} toEmail - 目标邮箱
 * @param {string} code - 6位验证码
 * @returns {Promise}
 */
async function sendVerificationCode(toEmail, code) {
    const mailOptions = {
        from: `"${process.env.SMTP_FROM_NAME || '轻小说App'}" <${process.env.SMTP_USER}>`,
        to: toEmail,
        subject: '【轻小说阅读App】注册验证码',
        html: `
            <div style="max-width: 500px; margin: 0 auto; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif;">
                <div style="background: linear-gradient(135deg, #4CAF50, #2196F3); padding: 30px; border-radius: 12px 12px 0 0;">
                    <h2 style="color: white; margin: 0;">轻小说阅读App</h2>
                </div>
                <div style="padding: 30px; background: #f9f9f9; border-radius: 0 0 12px 12px; text-align: center;">
                    <p style="color: #666; font-size: 16px; margin-bottom: 20px;">您的注册验证码为：</p>
                    <div style="background: #fff; display: inline-block; padding: 15px 40px; border-radius: 8px;
                                border: 2px dashed #4CAF50; letter-spacing: 10px; font-size: 32px; font-weight: bold; color: #333;">
                        ${code}
                    </div>
                    <p style="color: #999; font-size: 14px; margin-top: 25px;">验证码有效期为 5 分钟，请尽快输入</p>
                    <p style="color: #ccc; font-size: 12px; margin-top: 20px;">如非本人操作，请忽略此邮件</p>
                </div>
            </div>
        `
    };

    const info = await transporter.sendMail(mailOptions);
    console.log(`[邮件发送成功] → ${toEmail} (MessageID: ${info.messageId})`);
    return info;
}

module.exports = { sendVerificationCode, transporter };
