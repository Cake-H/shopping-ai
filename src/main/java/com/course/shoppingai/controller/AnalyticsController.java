package com.course.shoppingai.controller;

import com.course.shoppingai.common.RequireRole;
import com.course.shoppingai.common.Result;
import com.course.shoppingai.model.ReportResponse;
import com.course.shoppingai.service.AnalyticsService;
import com.course.shoppingai.service.ReportExportService;
import com.course.shoppingai.service.SmartReportService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequireRole("ADMIN")
public class AnalyticsController {
    private static final Logger log = LoggerFactory.getLogger(AnalyticsController.class);

    private final AnalyticsService analyticsService;
    private final SmartReportService smartReportService;
    private final ReportExportService reportExportService;

    public AnalyticsController(AnalyticsService analyticsService,
                               SmartReportService smartReportService,
                               ReportExportService reportExportService) {
        this.analyticsService = analyticsService;
        this.smartReportService = smartReportService;
        this.reportExportService = reportExportService;
    }

    @GetMapping("/overview")
    public Result<Map<String, Object>> overview() {
        log.info("调用 AnalyticsService.overview，查询数据总览");
        return Result.ok(analyticsService.overview());
    }

    @GetMapping("/charts/category")
    public Result<List<Map<String, Object>>> categoryRevenue() {
        log.info("调用 AnalyticsService.categoryRevenue，查询品类销售额图表数据");
        return Result.ok(analyticsService.categoryRevenue());
    }

    @GetMapping("/charts/season")
    public Result<List<Map<String, Object>>> seasonRevenue() {
        log.info("调用 AnalyticsService.seasonRevenue，查询季节销售额图表数据");
        return Result.ok(analyticsService.seasonRevenue());
    }

    @GetMapping("/charts/payment")
    public Result<List<Map<String, Object>>> paymentMethod() {
        log.info("调用 AnalyticsService.paymentMethod，查询支付方式图表数据");
        return Result.ok(analyticsService.paymentMethod());
    }

    @GetMapping("/charts/gender")
    public Result<List<Map<String, Object>>> genderRevenue() {
        log.info("调用 AnalyticsService.genderRevenue，查询性别销售额图表数据");
        return Result.ok(analyticsService.genderRevenue());
    }

    @GetMapping("/report")
    public Result<ReportResponse> report() {
        log.info("调用 SmartReportService.generate，生成智能分析报告");
        return Result.ok(smartReportService.generate());
    }

    @GetMapping("/report/export")
    public ResponseEntity<byte[]> exportReport() throws Exception {
        log.info("调用 SmartReportService.generate + ReportExportService.exportWord，导出智能分析报告 Word");
        ReportResponse report = smartReportService.generate();
        byte[] bytes = reportExportService.exportWord(report);
        String filename = "购物行为智能分析报告_" +
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmm")) + ".docx";
        String encoded = URLEncoder.encode(filename, StandardCharsets.UTF_8).replace("+", "%20");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encoded)
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
                .body(bytes);
    }
}
