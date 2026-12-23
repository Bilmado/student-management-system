package com.university.sms.controller;

import com.university.sms.dto.AttendanceTrendPoint;
import com.university.sms.dto.DashboardSummary;
import com.university.sms.dto.RiskAssessment;
import com.university.sms.service.DashboardService;
import com.university.sms.service.RiskService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
@PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
public class DashboardController {

    private final DashboardService dashboardService;
    private final RiskService riskService;

    public DashboardController(DashboardService dashboardService, RiskService riskService) {
        this.dashboardService = dashboardService;
        this.riskService = riskService;
    }

    @GetMapping("/summary")
    public DashboardSummary summary() {
        return dashboardService.summary();
    }

    @GetMapping("/grade-distribution")
    public Map<String, Long> gradeDistribution() {
        return dashboardService.gradeDistribution();
    }

    @GetMapping("/attendance-trend")
    public List<AttendanceTrendPoint> attendanceTrend(@RequestParam(defaultValue = "30") int days) {
        return dashboardService.attendanceTrend(days);
    }

    @GetMapping("/gpa-by-class")
    public Map<String, Double> gpaByClass() {
        return dashboardService.averageGpaByClass();
    }

    @GetMapping("/at-risk")
    public List<RiskAssessment> atRisk() {
        return riskService.atRiskStudents();
    }
}
