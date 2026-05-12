/**
 * 补全已入库小说的元数据（作者/分类/简介/封面）
 * 用法: node scripts/updateMeta.js
 */
const https = require('https');
const http = require('http');
const { JSDOM } = require('jsdom');
const Database = require('better-sqlite3');
const path = require('path');

const BASE_URL = 'https://www.bequke.com';
const CATEGORY_MAP = { '玄幻': '玄幻', '奇幻': '玄幻', '武侠': '仙侠', '仙侠': '仙侠', '都市': '都市', '历史': '历史', '科幻': '科幻', '游戏': '游戏', '其他': '其他' };

function fetch(url) {
    return new Promise((resolve, reject) => {
        const client = url.startsWith('https') ? https : http;
        const req = client.get(url, {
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

async function fetchWithRetry(url, retries = 3) {
    for (let i = 1; i <= retries; i++) {
        try { return await fetch(url); } catch(e) {
            if (i < retries) { await new Promise(r => setTimeout(r, 3000)); }
            else throw e;
        }
    }
}

async function getNovelMeta(url) {
    try {
        const html = await fetchWithRetry(url);
        const doc = new JSDOM(html, {}).window.document;

        // 标题
        let title = '';
        const bt = doc.querySelector('.booktitle') || doc.querySelector('h1');
        title = bt?.textContent?.trim() || '';

        // 分类 - 面包屑
        let category = '其他';
        const bc = doc.querySelector('.breadcrumb');
        if (bc) {
            for (const a of bc.querySelectorAll('li a')) {
                const t = a.textContent.trim();
                if (!['笔趣阁'].includes(t) && t.length > 0 && !t.includes('首页')) { category = t; break; }
            }
        }

        // 封面
        let cover_url = '';
        const img = doc.querySelector('.book img') || doc.querySelector(`img[alt="${title}"]`);
        if (img) {
            cover_url = img.getAttribute('src') || img.getAttribute('data-src') || '';
            // 确保是完整URL
            if (cover_url && !cover_url.startsWith('http')) {
                cover_url = `${BASE_URL}${cover_url}`;
            }
            // 防止重复拼接
            const dupIdx = cover_url.indexOf(BASE_URL, 1);
            if (dupIdx > 0) {
                cover_url = cover_url.substring(0, dupIdx);
            }
        }

        // 简介
        let description = '';
        for (const p of doc.querySelectorAll('p')) {
            const t = p.textContent.trim();
            if ((t.includes('简介') || t.includes('介绍')) && t.length > 20) {
                const m = t.match(/(?:简介|介绍)[：:]\s*(.+)/);
                if (m) { description = m[1].trim(); break; }
            }
        }

        // 状态
        let status = '连载中';
        for (const p of doc.querySelectorAll('p')) {
            const t = p.textContent.trim();
            if (t.includes('状态') || t.includes('完结') || t.includes('连载')) {
                status = t.includes('完结') ? '已完结' : '连载中'; break;
            }
        }

        return { title, category, cover_url, description, status };
    } catch (e) {
        console.error(`  ❌ ${url}: ${e.message}`);
        return null;
    }
}

(async () => {
    console.log('\n📝 补全小说元数据\n');

    const dbPath = path.join(__dirname, '../config/data/app.db');
    const db = new Database(dbPath);

    // 获取所有小说
    const novels = db.prepare('SELECT id, title FROM novels').all();
    console.log(`  数据库中共 ${novels.length} 本小说\n`);

    let updated = 0;

    for (let i = 0; i < novels.length; i++) {
        const novel = novels[i];

        // 尝试从排行榜获取URL，或构造URL
        // 已入库的小说URL需要重新查找，这里用标题搜索详情页
        // 先尝试用已有的URL模式
        console.log(`[${i + 1}/${novels.length}] 《${novel.title}》...`);

        // 从hot列表找对应URL
        try {
            const hotHtml = await fetchWithRetry(`${BASE_URL}/top`);
            const hotDoc = new JSDOM(hotHtml, {}).window.document;

            let targetUrl = null;
            const lis = hotDoc.querySelectorAll('li');
            for (const li of lis) {
                const a = li.querySelector('a[href*="/xiaoshuo/"]');
                if (a) {
                    const linkTitle = a.textContent.trim();
                    // 模糊匹配：互相包含即可（处理标题差异）
                    if (linkTitle.includes(novel.title) || novel.title.includes(linkTitle)) {
                        let href = a.getAttribute('href') || '';
                        targetUrl = href.startsWith('http') ? href : `${BASE_URL}${href}`;
                        console.log(`  🔗 匹配到: "${linkTitle}" → ${targetUrl}`);
                        break;
                    }
                }
            }

            if (!targetUrl) {
                console.log(`  ⏭️ 排行榜未找到，跳过\n`);
                continue;
            }

            const meta = await getNovelMeta(targetUrl);
            if (!meta) continue;

            db.prepare(`
                UPDATE novels SET category=?, cover_url=?, description=?, status=?
                WHERE id=?
            `).run(meta.category, meta.cover_url, meta.description, meta.status, novel.id);

            console.log(`  ✅ 分类=${meta.category}, 封面=${meta.cover_url ? '有' : '无'}, 简介=${meta.description.substring(0, 30)}...\n`);
            updated++;

        } catch (e) {
            console.error(`  ❌ 错误: ${e.message}\n`);
        }

        // 避免请求太快
        if (i < novels.length - 1) await new Promise(r => setTimeout(r, 800));
    }

    console.log(`\n${'='.repeat(40)}`);
    console.log(`✅ 完成！更新了 ${updated}/${novels.length} 本小说`);
    console.log('='.repeat(40) + '\n');

    db.close();
})();
