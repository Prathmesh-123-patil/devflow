
package com.devflow.devflow_backend.controller;

import com.devflow.devflow_backend.dto.SprintReportResponse;
import com.devflow.devflow_backend.service.SprintReportService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping(
        "/api/organizations/{organizationId}/projects/{projectId}/sprints/{sprintId}/report"
)
public class SprintReportController {

    private final SprintReportService sprintReportService;

    public SprintReportController(
            SprintReportService sprintReportService) {
        this.sprintReportService = sprintReportService;
    }

    // GET SPRINT REPORT
    @GetMapping
    public SprintReportResponse getSprintReport(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @PathVariable Long sprintId) {

        return sprintReportService.generateReport(
                organizationId,
                projectId,
                sprintId
        );
    }

    // GET SPRINT BURNDOWN DATA
    @GetMapping("/burndown")
    public Map<String, Object> getSprintBurndown(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @PathVariable Long sprintId) {

        return sprintReportService.generateBurndown(
                organizationId,
                projectId,
                sprintId
        );
    }
}
