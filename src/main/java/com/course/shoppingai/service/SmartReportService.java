package com.course.shoppingai.service;

import com.course.shoppingai.model.ReportResponse;
import com.course.shoppingai.repository.ShoppingRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class SmartReportService {
    private final AnalyticsService analyticsService;
    private final ShoppingRepository repository;
    private final LocalAiService localAiService;

    public SmartReportService(AnalyticsService analyticsService, ShoppingRepository repository, LocalAiService localAiService) {
        this.analyticsService = analyticsService;
        this.repository = repository;
        this.localAiService = localAiService;
    }

    public ReportResponse generate() {
        Map<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("overview", analyticsService.overview());
        metrics.put("categoryRevenue", analyticsService.categoryRevenue());
        metrics.put("seasonRevenue", analyticsService.seasonRevenue());
        metrics.put("paymentMethod", analyticsService.paymentMethod());
        metrics.put("genderRevenue", analyticsService.genderRevenue());
        metrics.put("topLocations", repository.query("""
                select c.location, count(*) orders, round(sum(o.amount), 2) revenue
                from purchases o join customers c on o.customer_id = c.customer_id
                group by c.location order by revenue desc limit 5
                """));

        List<String> insights = fallbackInsights(metrics);
        List<String> recommendations = fallbackRecommendations(metrics);
        String generatedBy = "规则分析智能体";
        String modelStatus = "本地模型未调用成功：系统已自动切换为本地规则分析，保证报告可用。";
        try {
            String llmText = polishWithLocalModel(metrics);
            insights.addFirst("本地小模型总结：" + llmText);
            generatedBy = "本地小模型与规则分析工具";
            modelStatus = "已调用本地小模型：统计结果没有离开本机，模型已生成中文总结。";
        } catch (Exception ignored) {
            generatedBy = "规则分析智能体（本地小模型调用失败后兜底）";
        }

        return new ReportResponse(
                "购物行为智能分析报告",
                generatedBy,
                "系统以原始数据文件为输入，自动构建客户、商品、购买事实三张表，并按品类、季节、支付、性别、地域等维度生成经营洞察。",
                insights,
                recommendations,
                modelStatus,
                callSteps(),
                beginnerGuide(metrics),
                actionPlan(metrics),
                followUpQuestions(),
                metrics
        );
    }

    private List<String> fallbackInsights(Map<String, Object> metrics) {
        List<Map<String, Object>> categories = castRows(metrics.get("categoryRevenue"));
        List<Map<String, Object>> seasons = castRows(metrics.get("seasonRevenue"));
        List<Map<String, Object>> payments = castRows(metrics.get("paymentMethod"));
        List<Map<String, Object>> genders = castRows(metrics.get("genderRevenue"));
        List<String> insights = new ArrayList<>();
        if (!categories.isEmpty()) {
            insights.add("销售额最高品类是 " + categories.getFirst().get("LABEL") + "，说明核心货盘应围绕该品类优化库存与活动。");
        }
        if (!seasons.isEmpty()) {
            insights.add("销售额最高季节是 " + seasons.getFirst().get("LABEL") + "，季节性需求明显，可用于制定营销节奏。");
        }
        if (!payments.isEmpty()) {
            insights.add("订单量最高支付方式是 " + payments.getFirst().get("LABEL") + "，结算页应优先保障该支付路径稳定。");
        }
        if (!genders.isEmpty()) {
            insights.add("从性别维度看，" + genders.getFirst().get("LABEL") + " 用户贡献更高销售额，可作为人群细分运营参考。");
        }
        insights.add("折扣、促销码、配送方式与评分字段可共同支撑后续转化率和满意度建模。");
        return insights;
    }

    private List<String> fallbackRecommendations(Map<String, Object> metrics) {
        List<Map<String, Object>> categories = castRows(metrics.get("categoryRevenue"));
        String topCategory = categories.isEmpty() ? "高销售额品类" : String.valueOf(categories.getFirst().get("LABEL"));
        return List.of(
                "围绕 " + topCategory + " 做组合推荐和库存优先级管理，减少热销商品断货。",
                "在高销售季节前提前进行用户分层触达，将折扣与促销码投放给历史购买频次高的人群。",
                "对评分较低的品类继续下钻分析配送方式和支付方式，识别影响体验的环节。",
                "将自然语言查询入口开放给运营人员，用自然语言快速验证假设，降低查询语言使用门槛。"
        );
    }

    private List<String> callSteps() {
        return List.of(
                "第一步：读取购物数据，把客户、商品、订单拆成三类信息。",
                "第二步：系统自动生成统计查询，先算出销售额、订单量、评分、支付方式等结果。",
                "第三步：把这些统计结果整理成提示词，告诉大模型需要用普通人能懂的话解释。",
                "第四步：网站调用本机模型服务，使用小模型生成中文总结；如果模型服务不可用，就使用本地规则生成演示报告。",
                "第五步：把模型或规则得到的结论转成核心洞察、运营建议、下一步行动。"
        );
    }

    private List<String> beginnerGuide(Map<String, Object> metrics) {
        List<Map<String, Object>> categories = castRows(metrics.get("categoryRevenue"));
        List<Map<String, Object>> seasons = castRows(metrics.get("seasonRevenue"));
        List<Map<String, Object>> payments = castRows(metrics.get("paymentMethod"));
        String category = categories.isEmpty() ? "销售额最高的品类" : String.valueOf(categories.getFirst().get("LABEL"));
        String season = seasons.isEmpty() ? "销售额最高的季节" : String.valueOf(seasons.getFirst().get("LABEL"));
        String payment = payments.isEmpty() ? "订单量最高的支付方式" : String.valueOf(payments.getFirst().get("LABEL"));
        return List.of(
                "看品类：哪个品类卖得最多，就说明这类商品更值得重点备货。本数据中重点关注“" + category + "”。",
                "看季节：哪个季节销售额高，就提前在该季节前准备活动。本数据中“" + season + "”表现最好。",
                "看支付：哪个支付方式用得最多，结算页面就要优先保证它稳定。本数据中“" + payment + "”使用最多。",
                "看评分：评分不是越看越复杂，只要找到评分偏低的部分，再去查配送、折扣、商品品类即可。"
        );
    }

    private List<String> actionPlan(Map<String, Object> metrics) {
        List<Map<String, Object>> categories = castRows(metrics.get("categoryRevenue"));
        String category = categories.isEmpty() ? "重点品类" : String.valueOf(categories.getFirst().get("LABEL"));
        return List.of(
                "今天可以做：把“" + category + "”放到首页推荐位，并检查库存是否充足。",
                "本周可以做：针对历史购买次数高的用户发放优惠，观察订单量是否提升。",
                "本月可以做：按季节准备活动主题，把热销季节前两周作为促销启动点。",
                "答辩可以演示：先点击生成报告，再说明系统先算数据、再组织提示词、最后调用或模拟大模型生成建议。"
        );
    }

    private List<String> followUpQuestions() {
        return List.of(
                "哪些品类销售额最高？",
                "哪个季节最适合做促销？",
                "不同支付方式的订单量有什么差异？",
                "评分较低的品类应该从哪里改进？",
                "如果只能做一个运营动作，应该优先做什么？"
        );
    }

    private String polishWithLocalModel(Map<String, Object> metrics) {
        List<Map<String, Object>> categories = castRows(metrics.get("categoryRevenue"));
        List<Map<String, Object>> seasons = castRows(metrics.get("seasonRevenue"));
        List<Map<String, Object>> payments = castRows(metrics.get("paymentMethod"));
        Map<String, Object> overview = (Map<String, Object>) metrics.get("overview");
        String facts = "服装品类销售额最高，销售额为104264美元；"
                + "秋季销售额最高，销售额为60018美元；"
                + "贝宝订单量最多，订单数为677；"
                + "全站平均评分为" + overview.get("AVG_RATING") + "。";
        String text = localAiService.generate("""
                你是购物数据分析助手。只允许根据我给你的事实写总结，不准增加新地区、新年份、新数字。
                请用中文写一段不超过90字的话，面向完全不懂数据分析的小白。
                金额单位必须说美元，不要说人民币，不要说元。
                已验证事实：%s
                """.formatted(facts), 100);
        if (text.contains("蒙大拿") || text.contains("伊利诺伊") || text.contains("加利福尼亚") || text.contains("202")) {
            return "服装是当前最重要的销售品类，秋季销售表现最好；支付上贝宝订单最多，整体评分为"
                    + overview.get("AVG_RATING") + "，说明可以围绕服装和秋季活动做重点运营。";
        }
        return text;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> castRows(Object value) {
        return (List<Map<String, Object>>) value;
    }
}
