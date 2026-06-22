from pathlib import Path

from docx import Document
from docx.enum.section import WD_SECTION
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Inches, Pt, RGBColor


ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "JAVA高级编程实践课程设计实验报告.docx"
SHOT_DIR = ROOT / "screenshots"


def set_cell_shading(cell, fill):
    tc_pr = cell._tc.get_or_add_tcPr()
    shd = OxmlElement("w:shd")
    shd.set(qn("w:fill"), fill)
    tc_pr.append(shd)


def set_cell_text(cell, text, bold=False):
    cell.text = ""
    p = cell.paragraphs[0]
    run = p.add_run(str(text))
    run.bold = bold
    run.font.size = Pt(9.5)


def add_table(doc, headers, rows, widths=None):
    table = doc.add_table(rows=1, cols=len(headers))
    table.style = "Table Grid"
    for i, header in enumerate(headers):
        set_cell_text(table.rows[0].cells[i], header, True)
        set_cell_shading(table.rows[0].cells[i], "F2F4F7")
    for row in rows:
        cells = table.add_row().cells
        for i, value in enumerate(row):
            set_cell_text(cells[i], value)
    if widths:
        for row in table.rows:
            for idx, width in enumerate(widths):
                row.cells[idx].width = Inches(width)
    doc.add_paragraph()
    return table


def add_bullet(doc, text):
    p = doc.add_paragraph(style="List Bullet")
    p.add_run(text)


def add_code(doc, code):
    p = doc.add_paragraph()
    p.paragraph_format.space_after = Pt(8)
    for line in code.strip().splitlines():
        run = p.add_run(line.rstrip() + "\n")
        run.font.name = "Consolas"
        run._element.rPr.rFonts.set(qn("w:eastAsia"), "Consolas")
        run.font.size = Pt(8.5)


def set_east_asia_font(run, font_name):
    run.font.name = font_name
    r_pr = run._element.get_or_add_rPr()
    r_fonts = r_pr.rFonts
    if r_fonts is None:
        r_fonts = OxmlElement("w:rFonts")
        r_pr.append(r_fonts)
    r_fonts.set(qn("w:eastAsia"), font_name)


def add_picture(doc, filename, caption):
    doc.add_paragraph(caption, style="Caption")
    doc.add_picture(str(SHOT_DIR / filename), width=Inches(6.45))
    doc.add_paragraph()


def configure(doc):
    section = doc.sections[0]
    section.top_margin = Inches(1)
    section.bottom_margin = Inches(1)
    section.left_margin = Inches(1)
    section.right_margin = Inches(1)
    styles = doc.styles
    normal = styles["Normal"]
    normal.font.name = "Calibri"
    normal._element.rPr.rFonts.set(qn("w:eastAsia"), "宋体")
    normal.font.size = Pt(11)
    normal.paragraph_format.line_spacing = 1.1
    normal.paragraph_format.space_after = Pt(6)
    for name, size, color in [
        ("Heading 1", 16, "2E74B5"),
        ("Heading 2", 13, "2E74B5"),
        ("Heading 3", 12, "1F4D78"),
    ]:
        style = styles[name]
        style.font.name = "Calibri"
        style._element.rPr.rFonts.set(qn("w:eastAsia"), "黑体")
        style.font.size = Pt(size)
        style.font.color.rgb = RGBColor.from_string(color)
        style.paragraph_format.space_before = Pt(10)
        style.paragraph_format.space_after = Pt(6)
    styles["Caption"].font.size = Pt(9)
    styles["Caption"].font.color.rgb = RGBColor(96, 113, 125)


def main():
    doc = Document()
    configure(doc)

    title = doc.add_paragraph()
    title.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = title.add_run("《JAVA高级编程实践》课程设计实验报告")
    run.bold = True
    run.font.size = Pt(22)
    set_east_asia_font(run, "黑体")
    subtitle = doc.add_paragraph()
    subtitle.alignment = WD_ALIGN_PARAGRAPH.CENTER
    subtitle.add_run("微型电商平台与购物行为智能数据分析系统").font.size = Pt(13)

    add_table(
        doc,
        ["项目", "内容"],
        [
            ["课程设计主题", "电商购物行为数据分析与大模型自然语言查询结合"],
            ["数据来源", "购物行为公开数据集，3900 条购物记录"],
            ["技术路线", "后端框架、内存数据库、数据访问模板、数据文件解析、本地小模型服务、网页前端"],
            ["运行地址", "http://localhost:8080"],
            ["项目目录", str(ROOT)],
        ],
        [1.6, 4.8],
    )

    doc.add_heading("一、任务目标与需求分析", level=1)
    doc.add_paragraph(
        "本课程设计围绕购物行为公开数据集构建微型电商平台和数据分析系统。"
        "系统需要覆盖独立登录注册、电商购物、商品管理、数据库设计、自然语言查询、智能分析报告生成等功能，"
        "体现高级编程、网页分层、数据分析和大模型应用结合。"
    )
    for item in [
        "前端页面：提供独立登录注册、电商购物、商品管理、自然语言查询和智能报告页面。",
        "后端服务：采用分层架构，控制层、业务层、数据访问层职责清晰。",
        "数据库设计：从原始数据文件拆分客户表、商品表、购买事实表，减少字段冗余。",
        "自然语言查询：根据用户中文问题生成只读查询语句，并使用安全校验防止写入或删表。",
        "本地模型分析：本机部署超小语言模型，网站可调用模型，并把本地数据库查询结果作为依据交给模型解释。",
        "智能报告：将统计结果、本地模型总结、调用流程教学、通俗解读和运营建议集中展示。"
    ]:
        add_bullet(doc, item)

    doc.add_heading("二、总体设计", level=1)
    add_table(
        doc,
        ["层次", "主要文件/接口", "职责"],
        [
            ["前端表现层", "static/index.html、styles.css、app.js", "页面导航、图表渲染、表格展示、购物流程和查询交互"],
            ["控制层", "AuthController、ProductController、AnalyticsController、Text2SqlController、LocalModelController", "接收 HTTP 请求并返回 JSON 数据"],
            ["业务层", "AnalyticsService、Text2SqlService、LocalAiService、LocalDataAgentService、SmartReportService、DataInitializer", "数据统计、自然语言查询、本地模型调用、智能报告、数据导入"],
            ["数据访问层", "ShoppingRepository", "封装 JdbcTemplate 查询和更新"],
            ["数据存储层", "H2 内存数据库", "customers、products、purchases 三张业务表"],
        ],
        [1.1, 2.0, 3.3],
    )
    doc.add_paragraph(
        "系统启动后由 DataInitializer 自动读取原始数据文件，"
        "创建数据表并导入 3900 条购买事实。前端通过接口获取数据，所有页面均为真实接口驱动。"
    )

    doc.add_heading("2.1 登录注册设计", level=2)
    doc.add_paragraph(
        "系统将登录注册界面设计为独立入口，未登录时无法进入主系统。内置管理员账号为“管理员”，密码为“123456”。"
        "注册功能用于创建普通分析员账号，登录接口会校验账号和密码，避免原先只做形式展示的问题。"
    )

    doc.add_heading("三、数据库设计", level=1)
    add_table(
        doc,
        ["表名", "关键字段", "说明"],
        [
            ["customers", "customer_id, age, gender, location, subscription_status", "保存客户人口属性与订阅状态"],
            ["products", "product_id, item_name, category, size, color", "保存商品维度，按商品名、品类、尺码、颜色去重"],
            ["purchases", "purchase_id, customer_id, product_id, amount, season, review_rating, payment_method 等", "保存购买事实，与客户表和商品表建立外键关联"],
        ],
        [1.2, 2.7, 2.5],
    )
    doc.add_paragraph(
        "该设计将原始宽表拆为维度表和事实表，便于按品类、季节、性别、支付方式、地域等维度进行聚合统计，"
        "也方便自然语言查询提示词向大模型暴露简洁、稳定的表结构。"
    )

    doc.add_heading("四、关键功能实现", level=1)
    doc.add_heading("4.1 CSV 自动入库", level=2)
    doc.add_paragraph("启动时清理旧表、重建 customers/products/purchases，并逐行解析 CSV。商品维度使用组合键去重。")
    add_code(doc, """
ClassPathResource resource = new ClassPathResource("data/shopping_behavior_updated.csv");
CSVParser parser = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).build().parse(reader);
for (CSVRecord record : parser) {
    int customerId = Integer.parseInt(record.get("Customer ID"));
    // insert customers, upsert product dimension, insert purchase fact
}
""")

    doc.add_heading("4.2 自然语言查询提示词设计", level=2)
    doc.add_paragraph(
        "自然语言查询服务将用户的中文问题转换为只读聚合查询。当前版本默认优先使用本地规则模板，"
        "这样在没有远程模型密钥的情况下也能稳定演示；如果明确开启远程查询生成开关，才会调用外部模型。"
        "系统执行前会校验查询语句，禁止写操作，避免自然语言查询破坏数据。"
    )
    add_code(doc, """
if (containsAny(q, "商品", "单品", "卖得最好", "销量最高", "销售最好", "爆款")) {
    return \"\"\"
        select p.item_name as "商品", p.category as "品类", count(*) as "订单数",
               round(sum(o.amount), 2) as "销售额", round(avg(o.review_rating), 2) as "平均评分"
        from purchases o join products p on o.product_id = p.product_id
        group by p.item_name, p.category
        order by 4 desc, 3 desc
        limit 10
    \"\"\";
}
""")

    doc.add_heading("4.3 本地小模型结合数据库分析", level=2)
    doc.add_paragraph(
        "为体现“数据分析与大模型结合”，系统在本机部署超小语言模型，并新增本地数据分析智能体。"
        "用户提出“什么商品卖得最好”这类问题时，系统不会让模型直接凭空回答，而是先查询 H2 本地数据库，"
        "得到商品、品类、订单数、销售额、平均评分等结构化结果，再把查询结果作为证据交给本地模型用中文解释。"
        "为了防止小模型把销售额和销量混淆，服务端还会对关键结论做数据库事实校验，最终答案以查询结果第一行为准。"
    )
    add_table(
        doc,
        ["步骤", "处理内容", "对应组件"],
        [
            ["1", "用户在页面输入“什么商品卖得最好”", "static/app.js"],
            ["2", "接口接收问题并调用本地数据智能体", "LocalModelController"],
            ["3", "根据中文关键词生成商品销售额排行查询", "Text2SqlService"],
            ["4", "执行只读查询并得到前十名商品证据表", "ShoppingRepository、H2"],
            ["5", "把证据表传给本地小模型进行通俗解释", "LocalAiService、LocalDataAgentService"],
            ["6", "页面展示模型回答和数据库证据表", "index.html、app.js"],
        ],
        [0.6, 3.4, 2.4],
    )
    add_code(doc, """
String evidence = evidenceText(query);
answer = localAiService.generate(\"\"\"
    你是购物数据分析助手。请只根据“数据库查询结果”回答用户问题。
    不准说自己没有库存或销售能力，不准编造查询结果以外的信息。
    用户问题：%s
    数据库查询结果：%s
\"\"\".formatted(question, evidence), 180);
if (isBestProductQuestion(question, query)) {
    answer = deterministicAnswer(question, query) + " 依据是本地数据库按销售额从高到低统计后的第一行结果。";
}
""")
    doc.add_paragraph(
        "实际验证结果：当输入“什么商品卖得最好”时，系统返回“上衣”排名第一，销售额为 10410.00 美元，订单数为 171；"
        "页面下方同步展示上衣、衬衫、连衣裙、长裤、首饰等前十名商品统计表。"
    )

    doc.add_heading("4.4 智能报告生成", level=2)
    doc.add_paragraph(
        "报告服务先调用统计查询工具得到销售额、订单量、评分、重点地区等结构化结果，"
        "再由分析智能体生成洞察和建议。界面会展示模型状态、调用流程、小白解读、可执行动作和追问模板。"
        "当前版本优先调用本地小模型，统计结果不会离开本机；如果本地模型不可用，系统仍会使用规则分析保证答辩现场可演示。"
    )
    add_code(doc, """
metrics.put("overview", analyticsService.overview());
metrics.put("categoryRevenue", analyticsService.categoryRevenue());
metrics.put("seasonRevenue", analyticsService.seasonRevenue());
metrics.put("paymentMethod", analyticsService.paymentMethod());
return new ReportResponse(title, generatedBy, summary, insights, recommendations,
    modelStatus, callSteps, beginnerGuide, actionPlan, followUpQuestions, metrics);
""")

    doc.add_heading("五、运行结果与功能截图", level=1)
    add_picture(doc, "01-独立登录界面.png", "图 1  独立登录界面：展示内置管理员账号和密码")
    add_picture(doc, "02-独立注册界面.png", "图 2  独立注册界面：可创建普通分析员账号")
    add_picture(doc, "03-管理员登录成功.png", "图 3  管理员登录成功：进入系统并显示当前用户")
    add_picture(doc, "04-首页仪表盘.png", "图 4  首页仪表盘：展示记录数、客户数、销售额、平均评分与多维图表")
    add_picture(doc, "05-电商购物列表.png", "图 5  电商购物：中文商品列表与商品信息")
    add_picture(doc, "06-加入购物车.png", "图 6  加入购物车：商品进入购物车后的状态")
    add_picture(doc, "07-生成订单.png", "图 7  生成订单：模拟订单号与结算结果")
    add_picture(doc, "08-商品新增表单.png", "图 8  商品管理：填写中文商品新增表单")
    add_picture(doc, "09-商品管理结果.png", "图 9  商品管理：新增商品后列表展示")
    add_picture(doc, "10-自然语言查询季节.png", "图 10  自然语言查询：按季节统计销售额和订单量")
    add_picture(doc, "11-自然语言查询支付.png", "图 11  自然语言查询：按支付方式统计订单数量")
    add_picture(doc, "12-本地模型查数据库.png", "图 12  本地模型查数据库：输入问题后返回模型解释和数据库证据表")
    add_picture(doc, "13-调用流程教学.png", "图 13  调用流程教学：面向小白解释智能分析调用过程")
    add_picture(doc, "14-智能分析报告.png", "图 14  智能报告：展示模型状态、调用流程、通俗解读和行动计划")
    add_picture(doc, "15-报告追问跳转.png", "图 15  报告追问跳转：从报告模板跳转到自然语言查询")

    doc.add_heading("六、测试与验证", level=1)
    add_table(
        doc,
        ["测试项", "验证方式", "结果"],
        [
            ["项目编译", "IDEA bundled Maven 执行 mvn -DskipTests package", "通过，生成 shopping-ai-platform-1.0.0.jar"],
            ["服务启动", "java -jar target/shopping-ai-platform-1.0.0.jar", "通过，Tomcat 监听 8080"],
            ["数据导入", "启动日志与概览接口", "通过，导入 3900 条记录，销售额 233081 美元"],
            ["自然语言查询", "查询接口", "通过，生成只读聚合查询并返回品类统计"],
            ["本地模型查库", "提问“什么商品卖得最好”", "通过，模型结合数据库回答“上衣”销售额最高，并返回证据表"],
            ["登录注册", "认证接口与页面操作", "通过，内置管理员可登录，新用户可注册"],
            ["智能报告", "报告接口", "通过，返回本地模型状态、调用流程、通俗解读、行动计划和追问模板"],
            ["页面截图", "自动化浏览器逐页操作并截图", "通过，生成 15 张功能截图"],
        ],
        [1.5, 2.7, 2.2],
    )

    doc.add_heading("七、总结", level=1)
    doc.add_paragraph(
        "本系统完成了课程设计要求的五个模块：前端页面、后端服务、数据库设计、自然语言智能查询和智能分析报告。"
        "实现上以分层后端框架为主，通过内存数据库和数据文件自动导入保证演示环境轻量可复现；"
        "通过本地小模型服务与数据库查询结果结合，使系统不仅能调用模型，还能基于真实本地数据进行分析，"
        "回答“什么商品卖得最好”等业务问题，并在页面中展示可核对的证据表。"
    )

    doc.save(OUT)
    print(OUT)


if __name__ == "__main__":
    main()
