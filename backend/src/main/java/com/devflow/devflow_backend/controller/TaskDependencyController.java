
package com.devflow.devflow_backend.controller;

import com.devflow.devflow_backend.dto.TaskDependencyResponse;
import com.devflow.devflow_backend.service.TaskDependencyService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/organizations/{organizationId}/projects/{projectId}/tasks/{taskId}/dependencies")
public class TaskDependencyController {

    private final TaskDependencyService dependencyService;

    public TaskDependencyController(TaskDependencyService dependencyService) {
        this.dependencyService = dependencyService;
    }

    @PostMapping("/{dependsOnTaskId}")
    public ResponseEntity<TaskDependencyResponse> addDependency(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @PathVariable Long dependsOnTaskId,
            Authentication authentication) {

        TaskDependencyResponse response = dependencyService.addDependency(
                organizationId, projectId, taskId, dependsOnTaskId,
                authentication.getName()
        );

        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<List<TaskDependencyResponse>> getDependencies(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            Authentication authentication) {

        return ResponseEntity.ok(
                dependencyService.getDependencies(
                        organizationId, projectId, taskId,
                        authentication.getName()
                )
        );
    }

    @GetMapping("/dependents")
    public ResponseEntity<List<TaskDependencyResponse>> getDependents(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            Authentication authentication) {

        return ResponseEntity.ok(
                dependencyService.getDependents(
                        organizationId, projectId, taskId,
                        authentication.getName()
                )
        );
    }

    @DeleteMapping("/{dependsOnTaskId}")
    public ResponseEntity<Void> removeDependency(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @PathVariable Long dependsOnTaskId,
            Authentication authentication) {

        dependencyService.removeDependency(
                organizationId, projectId, taskId, dependsOnTaskId,
                authentication.getName()
        );

        return ResponseEntity.noContent().build();
    }
}
