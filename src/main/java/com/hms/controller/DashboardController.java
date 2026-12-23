package com.hms.controller;

import com.hms.model.DashboardStats;
import com.hms.service.DashboardService;

public class DashboardController {
    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    public DashboardStats loadLiveStats() {
        return dashboardService.loadLiveStats();
    }
}
