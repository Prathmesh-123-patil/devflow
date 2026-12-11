
package com.devflow.devflow_backend.controller;

import com.devflow.devflow_backend.dto.TaskDependencyGraphResponse;
import com.devflow.devflow_backend.service.TaskDependencyService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(
        "/api/organizations/{organizationId}/projects/{projectId}/dependencies"
)
public class TaskDependencyGraphController {

    private final TaskDependencyService dependencyService;

    public TaskDependencyGraphController(
            TaskDependencyService dependencyService) {
        this.dependencyService = dependencyService;
    }

    @GetMapping("/graph")
    public ResponseEntity<TaskDependencyGraphResponse> getDependencyGraph(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            Authentication authentication) {

        return ResponseEntity.ok(
                dependencyService.getDependencyGraph(
                        organizationId,
                        projectId,
                        authentication.getName()
                )
        );
    }
}
