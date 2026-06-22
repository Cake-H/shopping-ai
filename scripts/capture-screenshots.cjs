const fs = require("fs/promises");
const path = require("path");
const { chromium } = require("playwright");

const root = path.resolve(__dirname, "..");
const outDir = path.join(root, "screenshots");

async function shot(page, name) {
  await page.screenshot({ path: path.join(outDir, `${name}.png`), fullPage: true });
}

(async () => {
  await fs.rm(outDir, { recursive: true, force: true });
  await fs.mkdir(outDir, { recursive: true });
  const browser = await chromium.launch({
    headless: true,
    executablePath: "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
  });
  const page = await browser.newPage({ viewport: { width: 1440, height: 1000 }, deviceScaleFactor: 1 });
  page.setDefaultTimeout(15000);

  await page.goto("http://localhost:8080", { waitUntil: "load" });
  await page.waitForTimeout(1200);
  await shot(page, "01-独立登录界面");

  await page.click('[data-auth="registerForm"]');
  await page.waitForTimeout(500);
  await shot(page, "02-独立注册界面");

  await page.click('[data-auth="loginForm"]');
  await page.click("#loginForm button");
  await page.waitForTimeout(800);
  await shot(page, "03-管理员登录成功");

  await shot(page, "04-首页仪表盘");

  await page.click('[data-view="shop"]');
  await page.waitForTimeout(400);
  await shot(page, "05-电商购物列表");
  await page.click("[data-cart]");
  await page.waitForTimeout(400);
  await shot(page, "06-加入购物车");
  await page.click("#checkoutBtn");
  await page.waitForTimeout(500);
  await shot(page, "07-生成订单");

  await page.click('[data-view="products"]');
  await page.fill("#itemName", "智能演示夹克");
  await page.fill("#category", "外套");
  await page.fill("#size", "中码");
  await page.fill("#color", "藏青色");
  await shot(page, "08-商品新增表单");
  await page.click('#productForm button');
  await page.waitForTimeout(900);
  await shot(page, "09-商品管理结果");

  await page.click('[data-view="query"]');
  await page.fill("#question", "按季节统计销售额和订单量");
  await page.click("#askBtn");
  await page.waitForTimeout(900);
  await shot(page, "10-自然语言查询季节");
  await page.fill("#question", "按支付方式统计订单数量");
  await page.click("#askBtn");
  await page.waitForTimeout(900);
  await shot(page, "11-自然语言查询支付");

  await page.click('[data-view="report"]');
  await page.click("#localModelBtn");
  await page.waitForTimeout(1600);
  await shot(page, "12-本地模型查数据库");

  await page.click("#explainBtn");
  await page.waitForTimeout(500);
  await shot(page, "13-调用流程教学");
  await page.click("#reportBtn");
  await page.waitForTimeout(1200);
  await shot(page, "14-智能分析报告");
  await page.click("[data-question]");
  await page.waitForTimeout(500);
  await shot(page, "15-报告追问跳转");

  await browser.close();
  console.log(`screenshots saved to ${outDir}`);
})();
