/**
 * 清洗章节内容中的HTML残留（</p>等标签）
 * 用法: node scripts/cleanContent.js
 */
const Database = require('better-sqlite3');
const path = require('path');

(async () => {
    const dbPath = path.join(__dirname, '../config/data/app.db');
    const db = new Database(dbPath);

    // 批量处理所有脏数据
    const dirty = db.prepare(`
        SELECT id, novel_id, title, content
        FROM chapters
        WHERE content LIKE '%<%' OR content LIKE '%&%' OR content LIKE '%</%'
    `).all();

    console.log(`\n🧹 找到 ${dirty.length} 条需要清洗的记录，开始处理...\n`);

    let cleaned = 0;
    for (const ch of dirty) {
        console.log(`  ID:${ch.id} | ${ch.title}`);
        console.log(`  原始前80字: ${ch.content.substring(0, 80)}...`);

        // 清洗
        let clean = ch.content
            .replace(/<\/?p[^>]*>/gi, '')
            .replace(/<br\s*\/?>/gi, '\n')
            .replace(/<[^>]+>/g, '')
            .replace(/&nbsp;/g, ' ')
            .replace(/&lt;/g, '<')
            .replace(/&gt;/g, '>')
            .replace(/&amp;/g, '&')
            .replace(/&quot;/g, '"')
            .replace(/\s{2,}/g, '\n\n')
            .replace(/^\n+|\n+$/g, '')
            .trim();

        if (clean !== ch.content) {
            db.prepare('UPDATE chapters SET content=? WHERE id=?').run(clean, ch.id);
            cleaned++;
            console.log(`  ✅ [${cleaned}/${dirty.length}] ${ch.title}: 已清洗\n`);
        } else {
            console.log(`  - 无变化\n`);
        }
    }

    // 统计总数
    const totalDirty = db.prepare(`
        SELECT COUNT(*) as cnt FROM chapters WHERE content LIKE '%<%' OR content LIKE '%&%'
    `).get();

    console.log(`\n${'='.repeat(40)}`);
    console.log(`✅ 清洗完成！共处理 ${cleaned} 条记录`);
    console.log('='.repeat(40) + '\n');

    // 最终验证
    const remaining = db.prepare(`SELECT COUNT(*) as cnt FROM chapters WHERE content LIKE '%<%' OR content LIKE '%</%'`).get();
    console.log(`📊 剩余含HTML标签的记录: ${remaining.cnt}\n`);
})();
