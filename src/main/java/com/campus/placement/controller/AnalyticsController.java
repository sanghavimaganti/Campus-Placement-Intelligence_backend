package com.campus.placement.controller;

import com.campus.placement.dto.AnalyticsDtos.AnalyticsSummaryResponse;
import com.campus.placement.dto.AnalyticsDtos.StudentInsightsResponse;
import com.campus.placement.service.EligibilityAnalyticsService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final EligibilityAnalyticsService analyticsService;

    public AnalyticsController(EligibilityAnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/summary")
    public AnalyticsSummaryResponse getPlacementSummary() {
        return analyticsService.generateAnalyticsSummary();
    }

    @GetMapping("/student-insights/{studentId}")
    public StudentInsightsResponse getStudentInsights(@PathVariable Long studentId) {
        return analyticsService.getStudentInsights(studentId);
    }
}
