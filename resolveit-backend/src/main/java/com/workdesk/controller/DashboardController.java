package com.workdesk.controller;

import com.workdesk.dto.response.CountMetricResponse;
import com.workdesk.dto.response.DashboardSummaryResponse;
import com.workdesk.service.DashboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST endpoints for role-scoped dashboard analytics under {@code /api/v1/dashboard}.
 */
@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/summary")
    public ResponseEntity<DashboardSummaryResponse> getSummary() {
        return ResponseEntity.ok(dashboardService.getSummary());
    }

    @GetMapping("/status-counts")
    public ResponseEntity<List<CountMetricResponse>> getStatusCounts() {
        return ResponseEntity.ok(dashboardService.getStatusCounts());
    }

    @GetMapping("/priority-counts")
    public ResponseEntity<List<CountMetricResponse>> getPriorityCounts() {
        return ResponseEntity.ok(dashboardService.getPriorityCounts());
    }

    @GetMapping("/category-counts")
    public ResponseEntity<List<CountMetricResponse>> getCategoryCounts() {
        return ResponseEntity.ok(dashboardService.getCategoryCounts());
    }
}
