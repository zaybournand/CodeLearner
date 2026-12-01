package com.learn2code.backend.dashboard.controller;

import com.learn2code.backend.dashboard.dto.DashboardDTO;
import com.learn2code.backend.dashboard.service.DashboardService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    public DashboardController(DashboardService dashboardService, com.learn2code.backend.auth.service.CurrentUser current) {
        this.dashboardService = dashboardService;
        this.current = current;
    }

    private final DashboardService dashboardService;

    private final com.learn2code.backend.auth.service.CurrentUser current;

    @GetMapping("/stats")
    public List<DashboardDTO> getDashboardStats(java.security.Principal principal) {
        return dashboardService.getUserStats(current.require(principal).getId());
    }
}
