// 查找指定小说在排行榜中的URL
const https = require('https');
const http = require('http');
const { JSDOM } = require('jsdom');

function fetch(url) {
    return new Promise((resolve, reject) => {
        const client = url.startsWith('https') ? https : http;
        const options = {
            headers: { 'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36' },
            timeout: 20000
        };
        const req = client.get(url, options, (res) => {
            if (res.statusCode >= 300 && res.statusCode < 400 && res.headers.location) {
                let u = res.headers.location;
                if (!u.startsWith('http')) u = 'https://www.bequke.com' + u;
                return fetch(u).then(resolve).catch(reject);
            }
            const chunks = [];
            res.on('data', c => chunks.push(c));
            res.on('end', () => resolve(Buffer.concat(chunks).toString()));
            res.on('error', reject);
        });
        req.on('error', reject);
        req.on('timeout', () => { req.destroy(); reject(new Error('timeout')); });
    });
}

(async () => {
    const keyword = process.argv[2] || '蛊';
    console.log(`\n🔍 搜索包含「${keyword}」的小说...\n`);
    try {
        const html = await fetch('https://www.bequke.com/top');
        const doc = new JSDOM(html, {}).window.document;
        const lis = doc.querySelectorAll('li');
        let found = false;
        for (const li of lis) {
            const a = li.querySelector('a[href*="/xiaoshuo/"]');
            if (a) {
                const t = a.textContent.trim();
                if (t.includes(keyword)) {
                    console.log(`  ${t}`);
                    console.log(`  🔗 https://www.bequke.com${a.getAttribute('href')}\n`);
                    found = true;
                }
            }
        }
        if (!found) console.log(`  未找到包含「${keyword}」的小说\n`);
    } catch (e) {
        console.error('错误:', e.message);
    }
})();
