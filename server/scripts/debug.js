/**
 * 调试脚本 - 获取 bequke.com/top 的原始HTML
 */
const https = require('https');

const url = 'https://www.bequke.com/top';

https.get(url, {
    headers: {
        'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36'
    }
}, (res) => {
    let data = '';
    res.on('data', chunk => data += chunk);
    res.on('end', () => {
        // 输出包含链接的部分
        const lines = data.split('\n');
        console.log(`总共 ${lines.length} 行\n`);

        // 找出所有含 href 的行
        let linkLines = [];
        for (let i = 0; i < lines.length; i++) {
            if (lines[i].includes('href')) {
                linkLines.push(`${i}: ${lines[i].trim()}`);
            }
        }

        console.log(`找到 ${linkLines.length} 行包含 href:\n`);
        linkLines.slice(0, 50).forEach(l => console.log(l));

        // 同时输出完整HTML到文件
        const fs = require('fs');
        fs.writeFileSync('/tmp/bequke_top.html', data);
        console.log(`\n完整HTML已保存到 /tmp/bequke_top.html (${data.length} 字节)`);
    });
}).on('error', e => console.error(e));
