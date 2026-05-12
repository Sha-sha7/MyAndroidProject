const https = require('https');
const http = require('http');
const fs = require('fs');
const path = require('path');
const { JSDOM } = require('jsdom');

/**
 * 爬取指定网站的封面图片
 *
 * 用法：
 *   node scripts/getCover.js <url> <outputFileName>
 *
 * 示例：
 *   node scripts/getCover.js "https://m.biquga.com/22_22959/" "guzhenren_new.jpg"
 */

async function fetchPage(url) {
    return new Promise((resolve, reject) => {
        const parsedUrl = new URL(url);
        const client = parsedUrl.protocol === 'https:' ? https : http;

        const options = {
            headers: {
                'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36',
                'Accept': 'text/html,application/xhtml+xml,application/xml;q=0.9,image/webp,*/*;q=0.8',
                'Accept-Language': 'zh-CN,zh;q=0.9,en;q=0.8',
                'Accept-Encoding': 'gzip, deflate',
                'Connection': 'keep-alive',
                'Upgrade-Insecure-Requests': 1
            }
        };

        const request = client.get(parsedUrl.href, options, (response) => {
            let data = '';

            response.on('data', (chunk) => {
                data += chunk;
            });

            response.on('end', () => {
                if (response.statusCode >= 200 && response.statusCode < 300) {
                    resolve(data);
                } else {
                    reject(new Error(`HTTP ${response.statusCode}: ${response.statusMessage}`));
                }
            });
        });

        request.on('error', (error) => {
            reject(error);
        });

        request.setTimeout(20000, () => {
            request.destroy();
            reject(new Error('Request timeout'));
        });
    });
}

async function downloadImage(imageUrl, outputPath) {
    return new Promise((resolve, reject) => {
        const parsedUrl = new URL(imageUrl);
        const client = parsedUrl.protocol === 'https:' ? https : http;

        const options = {
            headers: {
                'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36',
                'Referer': 'https://m.biquga.com/',
                'Accept': 'image/webp,image/apng,image/*,*/*;q=0.8',
                'Accept-Language': 'zh-CN,zh;q=0.9,en;q=0.8'
            }
        };

        const request = client.get(imageUrl, options, (response) => {
            if (response.statusCode >= 200 && response.statusCode < 300) {
                const fileStream = fs.createWriteStream(outputPath);

                response.pipe(fileStream);

                fileStream.on('finish', () => {
                    fileStream.close();
                    console.log(`图片已保存到: ${outputPath}`);
                    resolve();
                });

                fileStream.on('error', (error) => {
                    reject(error);
                });
            } else {
                reject(new Error(`下载图片失败: HTTP ${response.statusCode}`));
            }
        });

        request.on('error', (error) => {
            reject(error);
        });

        request.setTimeout(30000, () => {
            request.destroy();
            reject(new Error('下载超时'));
        });
    });
}

function extractImageUrl(html, selectors) {
    try {
        const dom = new JSDOM(html);
        const document = dom.window.document;

        for (const selector of selectors) {
            const element = document.querySelector(selector);
            if (element) {
                // 尝试获取不同属性的URL
                let imageUrl = element.getAttribute('src') ||
                              element.getAttribute('data-src') ||
                              element.getAttribute('data-original') ||
                              element.style.backgroundImage;

                if (imageUrl && imageUrl.includes('url(')) {
                    // 处理 background-image: url(...) 格式
                    imageUrl = imageUrl.match(/url\(["']?(.*?)["']?\)/)[1];
                }

                if (imageUrl) {
                    return imageUrl;
                }
            }
        }

        // 如果常规选择器找不到，尝试正则表达式查找图片链接
        const imgRegex = /<img[^>]+src\s*=\s*["']([^"']+)["'][^>]*>/gi;
        let match;
        while ((match = imgRegex.exec(html)) !== null) {
            const src = match[1];
            if (src.includes('cover') || src.includes('book') || src.includes('face') ||
                src.includes('image') || src.includes('pic') || src.includes('front')) {
                return src;
            }
        }

        // 特别处理biquga.com的Open Graph标签
        const ogImageMatch = html.match(/<meta[^>]*property=["']og:image["'][^>]*content=["']([^"']*)["'][^>]*\/?>/i);
        if (ogImageMatch) {
            return ogImageMatch[1];
        }

        // 尝试查找所有的图片链接，返回第一个可能的封面
        const allImgMatches = html.match(/<img[^>]+src\s*=\s*["']([^"']+)["'][^>]*>/gi);
        if (allImgMatches) {
            for (const imgTag of allImgMatches) {
                const srcMatch = imgTag.match(/src\s*=\s*["']([^"']+)["']/);
                if (srcMatch) {
                    const src = srcMatch[1];
                    // 排除一些明显不是封面的图片
                    if (!src.includes('logo') && !src.includes('ads') && !src.includes('banner') &&
                        !src.includes('icon') && !src.includes('button') && !src.includes('loading')) {
                        return src;
                    }
                }
            }
        }
    } catch (error) {
        console.error('解析HTML失败:', error.message);
    }

    return null;
}

function resolveUrl(relativeUrl, baseUrl) {
    try {
        return new URL(relativeUrl, baseUrl).href;
    } catch (error) {
        return relativeUrl;
    }
}

async function main() {
    const args = process.argv.slice(2);

    if (args.length < 2) {
        console.log('用法: node scripts/getCover.js <url> <outputFileName>');
        console.log('示例: node scripts/getCover.js "https://m.biquga.com/22_22959/" "guzhenren_new.jpg"');
        process.exit(1);
    }

    const url = args[0].trim();
    const outputFileName = args[1].trim();

    console.log(`正在爬取页面: ${url}`);

    try {
        // 获取页面HTML
        const html = await fetchPage(url);
        console.log('页面获取成功');

        // 尝试多种选择器来找到封面图片
        const selectors = [
            'meta[property="og:image"]',           // Open Graph image
            'meta[name="og:image"]',               // Alternate Open Graph
            'meta[name="twitter:image"]',          // Twitter card image
            '#fmimg img',                          // 小说封面常用选择器
            '#sidebar img',                        // 侧边栏图片
            '.book-img img',                       // 一些网站的封面类名
            '.cover img',                          // 封面图片
            '.pic img',                            // 图片容器
            'img.book-cover',                      // 书封面类
            'img[src*="cover"]',                   // 包含cover的图片
            'img[src*="book"]',                    // 包含book的图片
            'img[src*="image"]',                   // 包含image的图片
            'img[src*="front"]',                   // 包含front的图片
            'img[src*="pic"]',                     // 包含pic的图片
            'img:first-of-type',                   // 第一张图片
            'img[src]'                             // 任意带src的图片
        ];

        let imageUrl = extractImageUrl(html, selectors);

        if (!imageUrl) {
            console.log('未找到封面图片，请尝试其他选择器或手动查找');
            // 输出页面中的所有图片链接供参考
            const allImages = html.match(/<img[^>]+src\s*=\s*["']([^"']+)["'][^>]*>/gi) || [];
            if (allImages.length > 0) {
                console.log('页面中找到以下图片:');
                for (const img of allImages) {
                    const src = img.match(/src\s*=\s*["']([^"']+)["']/)[1];
                    console.log('  -', src);
                }
            }
            return;
        }

        console.log(`发现可能的封面图片: ${imageUrl}`);

        // 解析相对URL为绝对URL
        imageUrl = resolveUrl(imageUrl, url);

        // 对于biquga.com的特殊处理
        if (imageUrl.startsWith('/img/') && url.includes('biquga.com')) {
            // 提取图片路径并构造完整URL
            const fullImageUrl = 'https://www.biquga.com' + imageUrl;
            console.log(`识别到biquga.com图片格式，转换为完整URL: ${fullImageUrl}`);
            imageUrl = fullImageUrl;
        }

        console.log(`解析后的封面图片URL: ${imageUrl}`);

        // 确定输出路径
        const outputPath = path.join(__dirname, '..', 'covers', outputFileName);

        // 下载图片
        await downloadImage(imageUrl, outputPath);

        console.log('封面图片下载完成');

        // 更新数据库中《蛊真人》的封面URL
        const db = require('../config/db');
        const result = db.prepare(
            `UPDATE novels SET cover_url = ? WHERE title = ?`
        ).run(`/covers/${outputFileName}`, '蛊真人');

        console.log(`数据库更新完成，影响行数: ${result.changes}`);

    } catch (error) {
        console.error('爬取过程中出现错误:', error.message);
        process.exit(1);
    }
}

main();