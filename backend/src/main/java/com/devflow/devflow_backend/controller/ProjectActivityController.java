
package com.devflow.devflow_backend.controller;

import com.devflow.devflow_backend.dto.ProjectActivityResponse;
import com.devflow.devflow_backend.service.TaskActivityService;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(
        "/api/organizations/{organizationId}/projects/{projectId}/activities"
)
public class ProjectActivityController {

    private final TaskActivityService taskActivityService;

    public ProjectActivityController(
            TaskActivityService taskActivityService) {

        this.taskActivityService = taskActivityService;
    }

    // GET PROJECT ACTIVITY FEED
    @GetMapping
    public ResponseEntity<Page<ProjectActivityResponse>> getProjectActivities(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @PageableDefault(size = 20) Pageable pageable,
            Authentication authentication) {

        Page<ProjectActivityResponse> activities =
                taskActivityService.getProjectActivities(
                        organizationId,
                        projectId,
                        authentication.getName(),
                        pageable
                );

        return ResponseEntity.ok(activities);
    }
}
