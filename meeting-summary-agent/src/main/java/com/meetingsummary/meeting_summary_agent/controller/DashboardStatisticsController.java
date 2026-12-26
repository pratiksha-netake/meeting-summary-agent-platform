package com.meetingsummary.meeting_summary_agent.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.meetingsummary.meeting_summary_agent.dto.DashboardStatisticsResponse;
import com.meetingsummary.meeting_summary_agent.service.DashboardStatisticsService;

@RestController
@RequestMapping("/api/dashboard")
@Tag(name = "Dashboard", description = "User meeting and action-item analytics")
public class DashboardStatisticsController {

    private final DashboardStatisticsService dashboardStatisticsService;

    public DashboardStatisticsController(DashboardStatisticsService dashboardStatisticsService) {
        this.dashboardStatisticsService = dashboardStatisticsService;
    }

    @Operation(summary = "Get dashboard statistics for the logged-in user")
    @GetMapping("/statistics")
    public ResponseEntity<DashboardStatisticsResponse> statistics() {
        return ResponseEntity.ok(dashboardStatisticsService.getStatistics());
    }
}