package com.course.shoppingai.controller;

import com.course.shoppingai.model.ReportResponse;
import com.course.shoppingai.service.AnalyticsService;
import com.course.shoppingai.service.SmartReportService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class AnalyticsController {
    private final AnalyticsService analyticsService;
    private final SmartReportService smartReportService;

    public AnalyticsController(AnalyticsService analyticsService, SmartReportService smartReportService) {
        this.analyticsService = analyticsService;
        this.smartReportService = smartReportService;
    }

    @GetMapping("/overview")
    public Map<String, Object> overview() {
        return analyticsService.overview();
    }

    @GetMapping("/charts/category")
    public List<Map<String, Object>> categoryRevenue() {
        return analyticsService.categoryRevenue();
    }

    @GetMapping("/charts/season")
    public List<Map<String, Object>> seasonRevenue() {
        return analyticsService.seasonRevenue();
    }

    @GetMapping("/charts/payment")
    public List<Map<String, Object>> paymentMethod() {
        return analyticsService.paymentMethod();
    }

    @GetMapping("/charts/gender")
    public List<Map<String, Object>> genderRevenue() {
        return analyticsService.genderRevenue();
    }

    @GetMapping("/report")
    public ReportResponse report() {
        return smartReportService.generate();
    }
}
