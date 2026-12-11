
package com.devflow.devflow_backend.controller;

import com.devflow.devflow_backend.dto.ProjectDashboardResponse;
import com.devflow.devflow_backend.service.ProjectDashboardService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(
        "/api/organizations/{organizationId}/projects/{projectId}/dashboard"
)
public class ProjectDashboardController {

    private final ProjectDashboardService dashboardService;

    public ProjectDashboardController(
            ProjectDashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public ResponseEntity<ProjectDashboardResponse> getDashboard(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            Authentication authentication) {

        ProjectDashboardResponse response =
                dashboardService.getDashboard(
                        organizationId,
                        projectId,
                        authentication.getName()
                );

        return ResponseEntity.ok(response);
    }
}
