// 调试：查看小说详情页的实际DOM结构
const https = require('https');
const { JSDOM } = require('jsdom');

function fetch(url) {
    return new Promise((resolve, reject) => {
        const req = https.get(url, {
            headers: { 'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36' },
            timeout: 20000
        }, (res) => {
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
    const url = process.argv[2] || 'https://www.bequke.com/xiaoshuo/3/3247/';
    console.log(`\n🔍 抓取: ${url}\n`);

    try {
        const html = await fetch(url);
        const doc = new JSDOM(html, {}).window.document;

        // 1. 检查 #info
        console.log('=== #info 区域 ===');
        const infoBox = doc.querySelector('#info');
        if (infoBox) {
            console.log('#info 存在！内容:');
            console.log(infoBox.textContent.substring(0, 500));

            // 打印所有子元素
            console.log('\n#info 子元素:');
            for (const child of infoBox.children) {
                console.log(`  <${child.tagName}>: ${child.textContent.trim().substring(0, 80)}`);
            }
        } else {
            console.log('#info 不存在！');
        }

        // 2. 查找 h1
        console.log('\n=== 标题 ===');
        const h1s = doc.querySelectorAll('h1');
        h1s.forEach((h, i) => {
            console.log(`h1[${i}]: "${h.textContent.trim()}" parent=<${h.parentElement?.tagName}> class=${h.parentElement?.className}`);
        });

        // 3. 查找包含"作者"/"类别"的文本
        console.log('\n=== 搜索作者/类别 ===');
        const allP = doc.querySelectorAll('p');
        for (const p of allP) {
            const t = p.textContent.trim();
            if ((t.includes('作者') || t.includes('类别') || t.includes('简介') || t.includes('介绍')) && t.length < 200) {
                console.log(`  p: "${t.substring(0, 100)}"`);
            }
        }

        // 4. 检查 #intro / 简介
        console.log('\n=== 简介区域 ===');
        const introSels = ['#intro', '.intro', '.book-intro', '#description', '.desc'];
        for (const sel of introSels) {
            const el = doc.querySelector(sel);
            if (el) {
                console.log(`${sel} 找到! 内容: "${el.textContent.trim().substring(0, 200)}"`);
            }
        }

        // 5. 封面图
        console.log('\n=== 封面 ===');
        const imgs = doc.querySelectorAll('img');
        let foundCover = false;
        for (const img of imgs) {
            const src = img.src || img.getAttribute('data-src') || '';
            if (src.includes('cover') || src.includes('pic') || src.includes('fmimg')) {
                console.log(`封面候选: ${src}`);
                foundCover = true;
            }
        }
        if (!foundCover) {
            // 列出所有img
            console.log('所有图片:');
            for (const img of Array.from(imgs).slice(0, 10)) {
                console.log(`  src="${img.src}" alt="${img.alt}" w=${img.width} h=${img.height}`);
            }
        }

        // 6. 页面主要区域结构
        console.log('\n=== body直接子元素 ===');
        const mainEls = ['div#main', 'div.main', 'div.container', 'div.book-info', 'div.detail', 'article'];
        for (const sel of mainEls) {
            const el = doc.querySelector(sel);
            if (el) {
                console.log(`${sel}: 存在! html前100字: ${el.innerHTML.substring(0, 150)}`);
            }
        }

        // 7. 打印body前3000字符
        console.log('\n=== body前2000字符 ===');
        console.log(doc.body.innerHTML.substring(0, 2000));

    } catch (e) {
        console.error('错误:', e.message);
    }
})();
