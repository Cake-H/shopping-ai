package com.course.shoppingai.service;

import com.course.shoppingai.model.ReportResponse;
import com.course.shoppingai.model.ReportSection;
import com.course.shoppingai.repository.ShoppingRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 任务五：智能分析报告（Langchain4j 智能体框架）。
 * <p>
 * 当 AnalyticsAgent 可用时，由大模型通过 Function Calling 自主调用 {@link AnalyticsTools}
 * 中的工具查询真实数据库，再生成结构化的总结/洞察/建议（ReportAnalysis）。
 * 不可用时降级为基于真实统计指标的规则分析，绝不使用硬编码数字。
 * <p>
 * metrics 始终由 AnalyticsService 直接计算，用于前端图表与卡片展示，保证数据一致。
 */
@Service
public class SmartReportService {
    private static final Logger log = LoggerFactory.getLogger(SmartReportService.class);

    private final AnalyticsService analyticsService;
    private final ShoppingRepository repository;
    private final ObjectProvider<AnalyticsAgent> agentProvider;

    public SmartReportService(AnalyticsService analyticsService,
                              ShoppingRepository repository,
                              ObjectProvider<AnalyticsAgent> agentProvider) {
        this.analyticsService = analyticsService;
        this.repository = repository;
        this.agentProvider = agentProvider;
    }

    public ReportResponse generate() {
        Map<String, Object> metrics = buildMetrics();

        List<String> insights;
        List<ReportSection> sections;
        List<String> recommendations;
        String summary;
        String generatedBy;
        String modelStatus;

        AnalyticsAgent agent = agentProvider.getIfAvailable();
        if (agent != null) {
            try {
                String raw = agent.writeReport("""
                        请生成一份面向商家的购物行为深度分析报告。请依次调用 overview、categoryStats、seasonStats、
                        paymentStats、genderStats、locationStats(5)、productStats(top,5)、productStats(bottom,5)、
                        ageStats、subscriptionStats、shippingStats、frequencyStats、ratingStats 等工具，
                        从品类定位、客群偏好、商品喜好、季节营销、支付转化、地域洞察六个维度组织结论。
                        工具调用完成后，直接输出纯 JSON 对象，不要任何说明文字，不要用 Markdown 代码块包裹。
                        """);
                ReportAnalysis analysis = ReportAnalysisParser.parse(raw);
                sections = buildSections(analysis);
                recommendations = safeList(analysis.recommendations());
                if (recommendations.isEmpty()) {
                    recommendations = fallbackRecommendations(metrics);
                }
                insights = flattenSections(sections);
                summary = analysis.summary() == null || analysis.summary().isBlank()
                        ? defaultSummary() : analysis.summary();
                generatedBy = "DeepSeek 智能体（Langchain4j AiServices + @Tool 多维度分析）";
                modelStatus = "已调用智能体，基于工具返回的真实数据生成六维经营分析报告。";
            } catch (Exception ex) {
                log.warn("智能体生成报告失败，降级为规则分析：{}", ex.getMessage());
                sections = fallbackSections(metrics);
                insights = flattenSections(sections);
                recommendations = fallbackRecommendations(metrics);
                summary = defaultSummary();
                generatedBy = "规则分析智能体（DeepSeek 调用失败后兜底）";
                modelStatus = "DeepSeek 智能体调用失败：" + ex.getMessage() + "；已自动切换为本地真实数据规则分析。";
            }
        } else {
            sections = fallbackSections(metrics);
            insights = flattenSections(sections);
            recommendations = fallbackRecommendations(metrics);
            summary = defaultSummary();
            generatedBy = "规则分析智能体（未配置 DeepSeek API Key）";
            modelStatus = "未配置 DeepSeek API Key：当前为基于真实统计指标的多维度规则分析。";
        }

        return new ReportResponse(
                "购物行为智能分析报告",
                generatedBy,
                summary,
                insights,
                sections,
                recommendations,
                modelStatus,
                callSteps(),
                beginnerGuide(metrics),
                actionPlan(metrics),
                followUpQuestions(),
                metrics
        );
    }

    private Map<String, Object> buildMetrics() {
        Map<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("overview", analyticsService.overview());
        metrics.put("categoryRevenue", analyticsService.categoryRevenue());
        metrics.put("seasonRevenue", analyticsService.seasonRevenue());
        metrics.put("paymentMethod", analyticsService.paymentMethod());
        metrics.put("genderRevenue", analyticsService.genderRevenue());
        metrics.put("topLocations", repository.query("""
                select c.location label, count(*) orders, round(sum(o.amount), 2) metric_value
                from purchases o join customers c on o.customer_id = c.customer_id
                group by c.location order by metric_value desc limit 5
                """));
        return metrics;
    }

    private String defaultSummary() {
        Map<String, Object> overview = (Map<String, Object>) buildMetrics().get("overview");
        return "本次报告基于 " + cell(overview, "records") + " 条购买记录、总销售额 "
                + cell(overview, "revenue") + " 美元生成，详见核心洞察与运营建议。";
    }

    private List<String> safeList(List<String> list) {
        return list == null ? List.of() : list.stream().filter(s -> s != null && !s.isBlank()).toList();
    }

    private List<ReportSection> buildSections(ReportAnalysis analysis) {
        List<ReportSection> sections = new ArrayList<>();
        addSection(sections, "品类定位分析", analysis.categoryPositioning());
        addSection(sections, "客群偏好分析", analysis.customerPreference());
        addSection(sections, "商品喜好分析", analysis.productAffinity());
        addSection(sections, "季节营销策略", analysis.seasonMarketing());
        addSection(sections, "支付与转化", analysis.paymentConversion());
        addSection(sections, "地域洞察", analysis.regionInsights());
        return sections.stream().filter(s -> s.items() != null && !s.items().isEmpty()).toList();
    }

    private void addSection(List<ReportSection> sections, String title, List<String> items) {
        List<String> safe = safeList(items);
        if (!safe.isEmpty()) {
            sections.add(new ReportSection(title, safe));
        }
    }

    private List<String> flattenSections(List<ReportSection> sections) {
        List<String> all = new ArrayList<>();
        for (ReportSection section : sections) {
            for (String item : section.items()) {
                all.add("【" + section.title() + "】" + item);
            }
        }
        return all;
    }

    @SuppressWarnings("unchecked")
    private List<ReportSection> fallbackSections(Map<String, Object> metrics) {
        List<ReportSection> sections = new ArrayList<>();
        sections.add(new ReportSection("品类定位分析", fallbackInsights(metrics)));
        List<Map<String, Object>> genders = (List<Map<String, Object>>) metrics.get("genderRevenue");
        if (genders != null && !genders.isEmpty()) {
            Map<String, Object> top = genders.getFirst();
            sections.add(new ReportSection("客群偏好分析", List.of(
                    cell(top, "label") + " 用户销售额 " + cell(top, "metric_value") + " 美元，平均客单价 "
                            + cell(top, "avg_order") + " 美元，可作为重点人群运营参考。")));
        }
        sections.add(new ReportSection("商品喜好与运营提示", List.of(
                "建议结合 productStats 工具进一步识别爆款与滞销款，优化首页推荐与库存结构。")));
        return sections;
    }

    @SuppressWarnings("unchecked")
    private List<String> fallbackInsights(Map<String, Object> metrics) {
        List<Map<String, Object>> categories = (List<Map<String, Object>>) metrics.get("categoryRevenue");
        List<Map<String, Object>> seasons = (List<Map<String, Object>>) metrics.get("seasonRevenue");
        List<Map<String, Object>> payments = (List<Map<String, Object>>) metrics.get("paymentMethod");
        List<Map<String, Object>> genders = (List<Map<String, Object>>) metrics.get("genderRevenue");
        List<String> insights = new ArrayList<>();
        if (categories != null && !categories.isEmpty()) {
            Map<String, Object> top = categories.getFirst();
            insights.add("销售额最高品类是 " + cell(top, "label") + "，销售额 "
                    + cell(top, "metric_value") + " 美元，核心货盘应围绕该品类优化库存与活动。");
        }
        if (seasons != null && !seasons.isEmpty()) {
            Map<String, Object> top = seasons.getFirst();
            insights.add("销售额最高季节是 " + cell(top, "label") + "，销售额 "
                    + cell(top, "metric_value") + " 美元，季节性需求明显，可用于制定营销节奏。");
        }
        if (payments != null && !payments.isEmpty()) {
            Map<String, Object> top = payments.getFirst();
            insights.add("订单量最高支付方式是 " + cell(top, "label") + "，订单数 "
                    + cell(top, "orders") + "，结算页应优先保障该支付路径稳定。");
        }
        if (genders != null && !genders.isEmpty()) {
            Map<String, Object> top = genders.getFirst();
            insights.add("从性别维度看，" + cell(top, "label") + " 用户贡献更高销售额（"
                    + cell(top, "metric_value") + " 美元），可作为人群细分运营参考。");
        }
        insights.add("折扣、促销码、配送方式与评分字段可共同支撑后续转化率和满意度建模。");
        return insights;
    }

    @SuppressWarnings("unchecked")
    private List<String> fallbackRecommendations(Map<String, Object> metrics) {
        List<Map<String, Object>> categories = (List<Map<String, Object>>) metrics.get("categoryRevenue");
        String topCategory = (categories == null || categories.isEmpty())
                ? "高销售额品类" : String.valueOf(cell(categories.getFirst(), "label"));
        return List.of(
                "围绕 " + topCategory + " 做组合推荐和库存优先级管理，减少热销商品断货。",
                "在高销售季节前提前进行用户分层触达，将折扣与促销码投放给历史购买频次高的人群。",
                "对评分较低的品类继续下钻分析配送方式和支付方式，识别影响体验的环节。",
                "将自然语言查询入口开放给运营人员，用自然语言快速验证假设，降低查询语言使用门槛。"
        );
    }

    private List<String> callSteps() {
        return List.of(
                "第一步：读取购物数据，把客户、商品、订单拆成三类信息存入 MySQL。",
                "第二步：智能体通过 @Tool 工具函数查询品类、季节、支付、性别、地域等维度的真实统计。",
                "第三步：把工具返回的真实数据作为事实，要求大模型只依据事实生成结论。",
                "第四步：Langchain4j AiServices 调用 DeepSeek，模型自主决定调用哪些工具并组织中文洞察。",
                "第五步：把模型结论转成核心洞察、运营建议、下一步行动；未配置 Key 时用本地规则兜底。"
        );
    }

    @SuppressWarnings("unchecked")
    private List<String> beginnerGuide(Map<String, Object> metrics) {
        List<Map<String, Object>> categories = (List<Map<String, Object>>) metrics.get("categoryRevenue");
        List<Map<String, Object>> seasons = (List<Map<String, Object>>) metrics.get("seasonRevenue");
        List<Map<String, Object>> payments = (List<Map<String, Object>>) metrics.get("paymentMethod");
        String category = (categories == null || categories.isEmpty()) ? "销售额最高的品类" : String.valueOf(cell(categories.getFirst(), "label"));
        String season = (seasons == null || seasons.isEmpty()) ? "销售额最高的季节" : String.valueOf(cell(seasons.getFirst(), "label"));
        String payment = (payments == null || payments.isEmpty()) ? "订单量最高的支付方式" : String.valueOf(cell(payments.getFirst(), "label"));
        return List.of(
                "看品类：哪个品类卖得最多，就说明这类商品更值得重点备货。本数据中重点关注“" + category + "”。",
                "看季节：哪个季节销售额高，就提前在该季节前准备活动。本数据中“" + season + "”表现最好。",
                "看支付：哪个支付方式用得最多，结算页面就要优先保证它稳定。本数据中“" + payment + "”使用最多。",
                "看评分：评分不是越看越复杂，只要找到评分偏低的部分，再去查配送、折扣、商品品类即可。"
        );
    }

    @SuppressWarnings("unchecked")
    private List<String> actionPlan(Map<String, Object> metrics) {
        List<Map<String, Object>> categories = (List<Map<String, Object>>) metrics.get("categoryRevenue");
        String category = (categories == null || categories.isEmpty()) ? "重点品类" : String.valueOf(cell(categories.getFirst(), "label"));
        return List.of(
                "今天可以做：把“" + category + "”放到首页推荐位，并检查库存是否充足。",
                "本周可以做：针对历史购买次数高的用户发放优惠，观察订单量是否提升。",
                "本月可以做：按季节准备活动主题，把热销季节前两周作为促销启动点。",
                "答辩可以演示：先点击生成报告，再说明系统先算数据、再组织提示词、最后调用 DeepSeek 智能体生成建议。"
        );
    }

    /**
     * 大小写兼容地从结果行取值：兼容 H2(大写) 与 MySQL(保留 SQL 别名原样)。
     */
    private Object cell(Map<String, Object> row, String key) {
        if (row == null) {
            return null;
        }
        if (row.containsKey(key)) {
            return row.get(key);
        }
        for (String candidate : new String[]{key.toUpperCase(), key.toLowerCase()}) {
            if (row.containsKey(candidate)) {
                return row.get(candidate);
            }
        }
        // 模糊匹配（仅当大小写都不完全命中时）
        for (Map.Entry<String, Object> entry : row.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(key)) {
                return entry.getValue();
            }
        }
        return null;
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
}
