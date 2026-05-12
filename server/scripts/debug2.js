/**
 * 调试脚本 - 获取小说详情页原始HTML
 */
const https = require('https');
const fs = require('fs');

const url = 'https://www.bequke.com/xiaoshuo/0/276/';

https.get(url, {
    headers: {
        'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36'
    }
}, (res) => {
    let data = '';
    res.on('data', chunk => data += chunk);
    res.on('end', () => {
        // 保存完整HTML
        fs.writeFileSync('/tmp/bequke_detail.html', data);

        const lines = data.split('\n');
        console.log(`总共 ${lines.length} 行, ${data.length} 字节\n`);

        // 找出所有关键结构
        for (let i = 0; i < lines.length; i++) {
            const line = lines[i].trim();
            // 关注：info、list、chapter、dl、dd、fmimg 等关键词
            if (/id=|class=|<h1|<dt|<dd|<dl|<div|<p>|<a\s+href/.test(line)) {
                console.log(`${i}: ${line.substring(0, 150)}`);
            }
        }

        console.log('\n完整HTML已保存到 /tmp/bequke_detail.html');
    });
}).on('error', e => console.error(e));
