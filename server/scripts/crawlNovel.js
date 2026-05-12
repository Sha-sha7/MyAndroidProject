/**
 * 小说数据爬虫脚本 - 适配 bequke.com
 *
 * 用法：
 *   node scripts/crawlNovel.js                    # 显示帮助
 *   node scripts/crawlNovel.js --mode=hot         # 获取热门小说列表
 *   node scripts/crawlNovel.js --mode=crawl --url=xxx    # 爬取指定小说全部章节
 *   node scripts/crawlNovel.js --mode=all         # 爬取热门前N本（默认3本）
 *   node scripts/crawlNovel.js --mode=all --count=5  # 爬取热门前5本
 */

const https = require('https');
const http = require('http');
const { JSDOM } = require('jsdom');

// ==================== 配置区 ====================

const CONFIG = {
    // bequke.com 笔趣阁站点
    baseUrl: 'https://www.bequke.com',

    // 请求延迟（毫秒）
    delay: 800,

    // 超时时间（毫秒）
    timeout: 20000,

    // 默认爬取数量
    defaultCount: 3,

    // 分类映射
    categoryMap: {
        '玄幻': '玄幻',
        '奇幻': '玄幻',
        '武侠': '仙侠',
        '仙侠': '仙侠',
        '都市': '都市',
        '历史': '历史',
        '科幻': '科幻',
        '游戏': '游戏',
        '其他': '其他'
    }
};

// ==================== 工具函数 ====================

// 带重试的请求
async function fetchWithRetry(url, retries = 3) {
    for (let attempt = 1; attempt <= retries; attempt++) {
        try {
            return await fetch(url);
        } catch (e) {
            const isTimeout = e.message.includes('ETIMEDOUT') || e.message.includes('超时');
            if (attempt < retries && isTimeout) {
                console.log(`      ⏳ 第${attempt}次超时，等待5秒后重试 (${retries - attempt}次剩余)...`);
                await sleep(5000);
            } else if (attempt < retries) {
                console.log(`      ⚠️ 第${attempt}次失败: ${e.message}，3秒后重试...`);
                await sleep(3000);
            } else {
                throw e;
            }
        }
    }
}

function fetch(url) {
    return new Promise((resolve, reject) => {
        const client = url.startsWith('https') ? https : http;
        const options = {
            headers: {
                'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36',
                'Accept': 'text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8',
                'Accept-Language': 'zh-CN,zh;q=0.9,en;q=0.8',
                'Accept-Encoding': 'identity',
            },
            timeout: CONFIG.timeout
        };

        const req = client.get(url, options, (res) => {
            if (res.statusCode >= 300 && res.statusCode < 400 && res.headers.location) {
                let redirectUrl = res.headers.location;
                if (!redirectUrl.startsWith('http')) {
                    redirectUrl = `${CONFIG.baseUrl}${redirectUrl}`;
                }
                return fetch(redirectUrl).then(resolve).catch(reject);
            }

            const chunks = [];
            res.on('data', chunk => chunks.push(chunk));
            res.on('end', () => resolve(Buffer.concat(chunks).toString('utf-8')));
            res.on('error', (e) => reject(new Error(`Response error: ${e.message}`)));
        });

        req.on('error', (e) => {
            const msg = e.message || JSON.stringify(e) || 'Unknown network error';
            reject(new Error(msg));
        });
        req.on('timeout', () => { req.destroy(); reject(new Error('请求超时')); });
    }).catch(e => {
        console.error(`      [DEBUG] fetch失败: ${url}`);
        console.error(`      [DEBUG] 错误类型: ${e.constructor.name}, 消息: ${e.message}`);
        console.error(`      [DEBUG] 完整错误:`, JSON.stringify(e));
        throw e;
    });
}

function sleep(ms) {
    return new Promise(resolve => setTimeout(resolve, ms));
}

function parseHtml(html) {
    return new JSDOM(html, { runScripts: 'outside-only' }).window.document;
}

// ==================== 核心爬取逻辑 ====================

/**
 * 获取热门小说排行榜 - 适配 bequke.com
 */
async function getHotNovels() {
    console.log(`\n🔥 正在获取 ${CONFIG.baseUrl}/top 排行榜...`);

    try {
        const html = await fetchWithRetry(`${CONFIG.baseUrl}/top`);
        const doc = parseHtml(html);

        const novels = [];
        const seenTitles = new Set();

        // bequke.com 的排行榜结构：
        // <li><span>1</span><a href="/xiaoshuo/0/637/" title="大道朝天">大道朝天</a>
        //     <a href="/author/猫腻">猫腻</a></li>

        const listItems = doc.querySelectorAll('li');

        for (const li of listItems) {
            // 查找包含 /xiaoshuo/ 的链接（小说链接）
            const novelLink = li.querySelector('a[href*="/xiaoshuo/"]');

            if (!novelLink) continue;

            const title = novelLink.textContent.trim();
            const href = novelLink.getAttribute('href');

            if (!title || title.length > 50 || seenTitles.has(title)) continue;
            if (title === 'MORE+' || title.includes('排行榜')) continue;

            seenTitles.add(title);

            // 获取作者（第二个链接）
            let author = '';
            const allLinks = li.querySelectorAll('a');
            for (const a of allLinks) {
                const aHref = a.getAttribute('href') || '';
                if (aHref.includes('/author/') && a !== novelLink) {
                    author = a.textContent.trim();
                    break;
                }
            }

            novels.push({
                title,
                author,
                url: href.startsWith('http') ? href : `${CONFIG.baseUrl}${href}`
            });

            if (novels.length >= 100) break;
        }

        console.log(`  ✅ 找到 ${novels.length} 本热门小说\n`);
        return novels;

    } catch (error) {
        console.error(`  ❌ 获取失败: ${error.message}`);
        console.error(`      错误详情: ${error.stack || '无堆栈'}`);
        return [];
    }
}

/**
 * 获取小说详情页信息 + 章节列表 - 适配 bequke.com
 */
async function getNovelDetail(novelUrl) {
    console.log(`\n📖 正在获取: ${novelUrl}`);

    try {
        const html = await fetchWithRetry(novelUrl);
        const doc = parseHtml(html);

        // ===== 解析基本信息 =====
        // bequke.com 实际结构（2026年4月确认）：
        // <h1 class="booktitle">蛊真人</h1>
        // <p>蛊真人小说简介：...</p>
        // <div class="book"><img src="cdn地址"></div>
        // <ol class="breadcrumb">...<li><a href="/sort/wuxia/">武侠仙侠</a></li>...

        // 标题
        const bookTitle = doc.querySelector('.booktitle');
        if (bookTitle) {
            title = bookTitle.textContent.trim();
        } else {
            const h1 = doc.querySelector('h1');
            title = h1?.textContent?.trim() || '';
        }

        // 从面包屑获取分类
        const breadcrumb = doc.querySelector('.breadcrumb');
        if (breadcrumb) {
            const crumbs = breadcrumb.querySelectorAll('li a');
            for (const crumb of crumbs) {
                const catText = crumb.textContent.trim();
                if (!['笔趣阁'].includes(catText) && catText.length > 0) {
                    category = catText;
                    break;
                }
            }
        }

        // 封面图 - 在 div.book 或 div.rank .left .book 中
        const coverImg = doc.querySelector('.book img') || doc.querySelector('img[alt="' + title + '"]');
        if (coverImg) {
            let src = coverImg.getAttribute('src') || coverImg.getAttribute('data-src') || '';
            if (src && !src.startsWith('http')) {
                src = `${CONFIG.baseUrl}${src}`;
            }
            cover_url = src;
        }

        // 作者 + 简介信息 - 在 p 标签中，格式如 "蛊真人小说简介：..."
        const allP = doc.querySelectorAll('p');
        for (const p of allP) {
            const t = p.textContent.trim();

            // 提取简介
            if (t.includes('简介') && !description && t.includes(title.substring(0, 2))) {
                const descMatch = t.match(/简介[：:]\s*(.+)/);
                if (descMatch) {
                    description = descMatch[1].trim();
                }
            }
        }

        // ===== 解析章节列表 =====
        // bequke.com 实际结构: <li><a href="/book/0/276/76131/" rel="chapter">第940章...</a></li>
        const chapters = [];

        // 方式1：最精确 - 用 rel="chapter" 属性选择器（bequke.com 专用标记）
        let chapterLinks = doc.querySelectorAll('a[rel="chapter"]');

        // 方式2：备用 - 匹配 /book/xx/xxx/xxxxx/ 格式的链接
        if (chapterLinks.length === 0) {
            const allLinks = doc.querySelectorAll('a[href]');
            for (const link of allLinks) {
                const href = link.getAttribute('href') || '';
                if (href.match(/\/book\/\d+\/\d+\/\d+/)) {
                    chapters.push({
                        title: link.textContent.trim(),
                        url: href.startsWith('http') ? href : `${CONFIG.baseUrl}${href}`
                    });
                }
            }
        } else {
            for (const link of chapterLinks) {
                const chTitle = link.getAttribute('title') || link.textContent.trim();
                const chHref = link.getAttribute('href') || '';

                if (chTitle && chHref) {
                    chapters.push({
                        title: chTitle,
                        url: chHref.startsWith('http') ? chHref : `${CONFIG.baseUrl}${chHref}`
                    });
                }
            }
        }

        console.log(`    找到 ${chapters.length} 个章节链接`);

        // 过滤掉公告/通知等非章节内容（不以「第X章」开头）
        const validChapters = chapters.filter(ch => /^第\d+章/.test(ch.title));
        if (validChapters.length > 0 && validChapters.length < chapters.length) {
            console.log(`    过滤掉 ${chapters.length - validChapters.length} 条非章节内容`);
        }

        // 按章节号从小到大排序
        validChapters.sort((a, b) => {
            const numA = parseInt(a.title.match(/第(\d+)章/)?.[1]) || 0;
            const numB = parseInt(b.title.match(/第(\d+)章/)?.[1]) || 0;
            return numA - numB;
        });

        // 用过滤+排序后的列表替换原列表
        chapters.length = 0;  // 清空原数组
        chapters.push(...validChapters);  // 填入有效章节

        if (chapters.length > 0) {
            console.log(`    排序后: 首=${chapters[0]?.title}, 尾=${chapters[chapters.length-1]?.title}`);
        }

        const novel = {
            title,
            author,
            description,
            category,
            cover_url,
            chapter_count: chapters.length,
            status,
            chapters
        };

        console.log(`  ✅ 《${title}》${author ? `- ${author}` : ''} | ${chapters.length}章`);
        return novel;

    } catch (error) {
        console.error(`  ❌ 获取失败: ${error.message}`);
        return null;
    }
}

/**
 * 获取单个章节内容
 */
async function getChapterContent(chapterUrl) {
    try {
        const html = await fetchWithRetry(chapterUrl);
        const doc = parseHtml(html);

        // 常见的内容选择器
        const selectors = [
            '#content',
            '.content',
            '#chapterContent',
            '.chapter-content',
            '.txt',
            '.read-content',
            'div[id="content"]'
        ];

        let content = '';
        for (const selector of selectors) {
            const el = doc.querySelector(selector);
            if (el) {
                content = el.innerHTML
                    .replace(/<br\s*\/?>/gi, '\n')
                    .replace(/<p[^>]*>/gi, '\n')
                    .replace(/<\/p>/gi, '')
                    .replace(/<[^>]+>/g, '')
                    .replace(/&nbsp;/g, ' ')
                    .replace(/&lt;/g, '<')
                    .replace(/&gt;/g, '>')
                    .replace(/&amp;/g, '&')
                    .replace(/&quot;/g, '"')
                    .trim();

                if (content.length > 50) break;  // 确保有足够内容
            }
        }

        return content;
    } catch (error) {
        console.error(`      ⚠️ 失败: ${error.message}`);
        return '';
    }
}

/**
 * 连接数据库并保存
 */
function getDB() {
    const Database = require('better-sqlite3');
    const path = require('path');
    const dbPath = path.join(__dirname, '../config/data/app.db');
    return new Database(dbPath);
}

function saveNovelToDB(db, novel) {
    const existing = db.prepare('SELECT id FROM novels WHERE title = ?').get(novel.title);
    if (existing) {
        console.log(`  ⏭️ 《${novel.title}》已存在`);
        return existing.id;
    }

    const result = db.prepare(`
        INSERT INTO novels (title, author, description, category, cover_url, chapter_count, status)
        VALUES (?, ?, ?, ?, ?, ?, ?)
    `).run(
        novel.title, novel.author, novel.description,
        novel.category, novel.cover_url,
        novel.chapter_count, novel.status
    );

    console.log(`  💾 《${novel.title}》已入库 (ID: ${result.lastInsertRowid})`);
    return result.lastInsertRowid;
}

async function saveChaptersToDB(db, novelId, chapters, startFrom = 0, maxChapters = 0) {
    // 如果有章节上限限制
    const limitedChapters = maxChapters > 0 ? chapters.slice(startFrom, startFrom + maxChapters) : chapters;

    let savedCount = 0;

    for (let i = 0; i < limitedChapters.length; i++) {
        const chapter = limitedChapters[i];
        const globalIndex = startFrom + i;

        // 检查是否已存在
        const existing = db.prepare(
            'SELECT id FROM chapters WHERE novel_id = ? AND title = ?'
        ).get(novelId, chapter.title);

        if (existing) continue;

        process.stdout.write(`  📄 [${globalIndex + 1}/${chapters.length}] ${chapter.title.substring(0, 20)}...`);

        const content = await getChapterContent(chapter.url);

        if (content && content.length > 20) {
            db.prepare(`
                INSERT INTO chapters (novel_id, chapter_order, title, content, word_count)
                VALUES (?, ?, ?, ?, ?)
            `).run(novelId, globalIndex + 1, chapter.title, content, content.length);

            console.log(` ✅ (${content.length}字)`);
            savedCount++;
        } else {
            console.log(` ❌ 内容为空`);
        }

        await sleep(CONFIG.delay);
    }

    // 更新统计
    const stats = db.prepare(
        'SELECT COUNT(*) as count, COALESCE(SUM(word_count), 0) as words FROM chapters WHERE novel_id = ?'
    ).get(novelId);

    db.prepare('UPDATE novels SET word_count = ?, chapter_count = ? WHERE id = ?')
        .run(stats.words, stats.count, novelId);

    return savedCount;
}

// ==================== 主程序 ====================

async function main() {
    console.log('');
    console.log('=================================');
    console.log('  🕷️  小说爬虫 - bequke.com');
    console.log('=================================');
    console.log('  🕷️  小说爬虫 - bequke.com');
    console.log('=================================');

    const args = process.argv.slice(2);

    // 解析参数
    const getArg = (name, defaultValue) => {
        const arg = args.find(a => a.startsWith(`--${name}=`));
        return arg ? arg.split('=')[1] : defaultValue;
    };

    const mode = getArg('mode', 'help');
    const targetUrl = getArg('url', '');
    const count = parseInt(getArg('count', CONFIG.defaultCount));
    const maxChapters = parseInt(getArg('chapters', '0')) || 0;  // 0表示不限制

    // 初始化数据库
    const Database = require('better-sqlite3');
    const path = require('path');
    const fs = require('fs');
    const dataDir = path.join(__dirname, '../config/data');
    if (!fs.existsSync(dataDir)) fs.mkdirSync(dataDir, { recursive: true });

    const dbPath = path.join(dataDir, 'app.db');
    const db = new Database(dbPath);
    db.pragma('journal_mode = WAL');

    // 创建表结构（与 config/db.js 保持一致）
    db.exec(`
        CREATE TABLE IF NOT EXISTS users (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            username TEXT UNIQUE NOT NULL,
            password TEXT NOT NULL,
            email TEXT DEFAULT '',
            nickname TEXT DEFAULT '',
            avatar TEXT DEFAULT '',
            created_at DATETIME DEFAULT CURRENT_TIMESTAMP
        );
        CREATE TABLE IF NOT EXISTS novels (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            title TEXT NOT NULL,
            author TEXT NOT NULL,
            category TEXT DEFAULT '其他',
            description TEXT DEFAULT '',
            cover_url TEXT DEFAULT '',
            word_count INTEGER DEFAULT 0,
            chapter_count INTEGER DEFAULT 0,
            status TEXT DEFAULT '连载中',
            created_at DATETIME DEFAULT CURRENT_TIMESTAMP
        );
        CREATE TABLE IF NOT EXISTS chapters (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            novel_id INTEGER NOT NULL,
            chapter_order INTEGER NOT NULL,
            title TEXT NOT NULL,
            content TEXT NOT NULL,
            word_count INTEGER DEFAULT 0,
            created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
            FOREIGN KEY (novel_id) REFERENCES novels(id) ON DELETE CASCADE
        );
        CREATE TABLE IF NOT EXISTS reading_progress (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            user_id INTEGER NOT NULL,
            novel_id INTEGER NOT NULL,
            chapter_id INTEGER NOT NULL,
            updated_at DATETIME DEFAULT CURRENT_TIMESTAMP,
            FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
            FOREIGN KEY (novel_id) REFERENCES novels(id) ON DELETE CASCADE,
            FOREIGN KEY (chapter_id) REFERENCES chapters(id) ON DELETE CASCADE,
            UNIQUE(user_id, novel_id)
        );
        CREATE TABLE IF NOT EXISTS favorites (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            user_id INTEGER NOT NULL,
            novel_id INTEGER NOT NULL,
            created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
            FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
            FOREIGN KEY (novel_id) REFERENCES novels(id) ON DELETE CASCADE,
            UNIQUE(user_id, novel_id)
        );
        CREATE TABLE IF NOT EXISTS email_verification_codes (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            email TEXT NOT NULL,
            code TEXT NOT NULL,
            created_at DATETIME DEFAULT (datetime('now', 'localtime')),
            used INTEGER DEFAULT 0,
            expire_at DATETIME DEFAULT (datetime('now', '+5 minutes', 'localtime'))
        );
    `);

    if (mode === 'hot') {
        // ========== 显示热门列表 ==========
        const novels = await getHotNovels();

        console.log('\n📖 热门小说 TOP 30:\n');
        novels.slice(0, 30).forEach((n, i) => {
            console.log(`  ${(i + 1).toString().padStart(2)}. ${n.title}`);
            console.log(`     🔗 ${n.url}`);
        });

        console.log(`\n💡 提示: 使用以下命令爬取指定小说:`);
        console.log(`   node scripts/crawlNovel.js --mode=crawl --url="${novels[0]?.url}"`);

    } else if (mode === 'crawl') {
        // ========== 爬取单本小说 ==========
        if (!targetUrl) {
            console.log('\n❌ 请指定 --url 参数\n');
            console.log('示例:');
            console.log('  node scripts/crawlNovel.js --mode=crawl --url="https://www.bequke.com/book/12345/"');
            process.exit(1);
        }

        console.log(`\n🎯 目标: ${targetUrl}\n`);

        const novel = await getNovelDetail(targetUrl);
        if (!novel) {
            console.log('\n❌ 无法获取小说信息');
            process.exit(1);
        }

        if (novel.chapters.length === 0) {
            console.log('\n⚠️ 未找到章节列表，请检查URL是否正确');
            process.exit(1);
        }

        const novelId = saveNovelToDB(db, novel);

        console.log(`\n📚 开始下载 ${novel.chapters.length} 个章节${maxChapters > 0 ? `（最多前${maxChapters}章）` : ''}...\n`);
        const savedCount = await saveChaptersToDB(db, novelId, novel.chapters, 0, maxChapters);

        console.log('\n' + '='.repeat(40));
        console.log(`  ✅ 完成！《${novel.title}》新增 ${savedCount} 章`);
        console.log('='.repeat(40) + '\n');

    } else if (mode === 'all') {
        // ========== 批量爬取 ==========
        console.log(`\n🚀 批量模式: 爬取热门前 ${count} 本小说${maxChapters > 0 ? `（每本最多${maxChapters}章）` : ''}\n`);

        const hotNovels = await getHotNovels();
        const targets = hotNovels.slice(0, count);

        let totalSaved = 0;
        let totalNovels = 0;

        for (let i = 0; i < targets.length; i++) {
            console.log(`\n${'='.repeat(50)}`);
            console.log(`  [${i + 1}/${targets.length}] ${targets[i].title}`);
            console.log('='.repeat(50));

            const novel = await getNovelDetail(targets[i].url);

            if (novel && novel.chapters.length > 0) {
                const novelId = saveNovelToDB(db, novel);
                // 前3本用 --chapters 参数，第4本起只爬20章
                const limitForThisNovel = i < 3 ? maxChapters : 20;
                const saved = await saveChaptersToDB(db, novelId, novel.chapters, 0, limitForThisNovel);
                totalSaved += saved;
                totalNovels++;
            }

            // 更长的间隔避免被封
            if (i < targets.length - 1) {
                console.log(`\n⏳ 等待 3 秒后继续...`);
                await sleep(3000);
            }
        }

        console.log('\n\n' + '='.repeat(50));
        console.log('  🎉 全部完成！');
        console.log(`  📖 共爬取: ${totalNovels} 本小说, ${totalSaved} 个章节`);
        console.log('='.repeat(50) + '\n');

    } else {
        // ========== 帮助信息 ==========
        console.log(`
📖 笔趣阁爬虫使用说明

用法:
  node scripts/crawlNovel.js --mode=hot              查看热门排行榜
  node scripts/crawlNovel.js --mode=crawl --url=<地址> 爬取单本小说
  node scripts/crawlNovel.js --mode=all               爬取热门前3本
  node scripts/crawlNovel.js --mode=all --count=5     爬取热门前5本
  node scripts/crawlNovel.js --mode=all --count=5 --chapters=50  每本只爬前50章

示例:
  # 1. 先看有哪些热门小说
  node scripts/crawlNovel.js --mode=hot

  # 2. 爬取你喜欢的小说（复制上面的URL）
  node scripts/crawlNovel.js --mode=crawl --url="https://www.bequke.com/book/xxxxx/"

  # 3. 或者一键批量爬取
  node scripts/crawlNovel.js --mode=all --count=3

  # 4. 每本只爬前50章（快速测试）
  node scripts/crawlNovel.js --mode=all --count=20 --chapters=50

注意:
  - 目标站点: ${CONFIG.baseUrl}
  - 请求间隔: ${CONFIG.delay}ms（防止被封）
  - 仅用于学习研究用途
        `);
    }

    // 显示统计
    const stats = {
        novels: db.prepare('SELECT COUNT(*) as count FROM novels').get().count,
        chapters: db.prepare('SELECT COUNT(*) as count FROM chapters').get().count
    };
    console.log(`\n📊 数据库当前: ${stats.novels} 本小说, ${stats.chapters} 个章节\n`);

    db.close();
}

main().catch(err => {
    console.error('致命错误:', err);
    process.exit(1);
});
