
package com.devflow.devflow_backend.controller;

import com.devflow.devflow_backend.dto.SprintRequest;
import com.devflow.devflow_backend.dto.SprintResponse;
import com.devflow.devflow_backend.dto.TaskResponse;
import com.devflow.devflow_backend.service.SprintService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/organizations/{organizationId}/projects/{projectId}/sprints")
public class SprintController {

    private final SprintService sprintService;

    public SprintController(SprintService sprintService) {
        this.sprintService = sprintService;
    }

    // CREATE SPRINT
    @PostMapping
    public ResponseEntity<SprintResponse> createSprint(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @Valid @RequestBody SprintRequest request,
            @AuthenticationPrincipal String email) {

        SprintResponse response = sprintService.createSprint(
                organizationId, projectId, request, email);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // GET ALL SPRINTS
    @GetMapping
    public ResponseEntity<List<SprintResponse>> getSprints(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @AuthenticationPrincipal String email) {

        return ResponseEntity.ok(
                sprintService.getSprints(organizationId, projectId, email));
    }

    // UPDATE SPRINT
    @PutMapping("/{sprintId}")
    public ResponseEntity<SprintResponse> updateSprint(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @PathVariable Long sprintId,
            @Valid @RequestBody SprintRequest request,
            @AuthenticationPrincipal String email) {

        return ResponseEntity.ok(sprintService.updateSprint(
                organizationId, projectId, sprintId, request, email));
    }

    // START SPRINT
    @PatchMapping("/{sprintId}/start")
    public ResponseEntity<SprintResponse> startSprint(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @PathVariable Long sprintId,
            @AuthenticationPrincipal String email) {

        return ResponseEntity.ok(sprintService.startSprint(
                organizationId, projectId, sprintId, email));
    }

    // COMPLETE SPRINT
    @PatchMapping("/{sprintId}/complete")
    public ResponseEntity<SprintResponse> completeSprint(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @PathVariable Long sprintId,
            @AuthenticationPrincipal String email) {

        return ResponseEntity.ok(sprintService.completeSprint(
                organizationId, projectId, sprintId, email));
    }

    // CANCEL SPRINT
    @PatchMapping("/{sprintId}/cancel")
    public ResponseEntity<SprintResponse> cancelSprint(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @PathVariable Long sprintId,
            @AuthenticationPrincipal String email) {

        return ResponseEntity.ok(sprintService.cancelSprint(
                organizationId, projectId, sprintId, email));
    }

    // ASSIGN TASK TO SPRINT
    @PostMapping("/{sprintId}/tasks/{taskId}")
    public ResponseEntity<TaskResponse> assignTaskToSprint(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @PathVariable Long sprintId,
            @PathVariable Long taskId,
            @AuthenticationPrincipal String email) {

        return ResponseEntity.ok(
                sprintService.assignTaskToSprint(
                        organizationId, projectId, sprintId, taskId, email));
    }

    // REMOVE TASK FROM SPRINT
    @DeleteMapping("/{sprintId}/tasks/{taskId}")
    public ResponseEntity<TaskResponse> removeTaskFromSprint(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @PathVariable Long sprintId,
            @PathVariable Long taskId,
            @AuthenticationPrincipal String email) {

        return ResponseEntity.ok(
                sprintService.removeTaskFromSprint(
                        organizationId, projectId, sprintId, taskId, email));
    }

    // GET ALL TASKS IN SPRINT
    @GetMapping("/{sprintId}/tasks")
    public ResponseEntity<List<TaskResponse>> getSprintTasks(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @PathVariable Long sprintId,
            @AuthenticationPrincipal String email) {

        return ResponseEntity.ok(
                sprintService.getSprintTasks(
                        organizationId, projectId, sprintId, email));
    }

    // GET SPRINT PROGRESS
    @GetMapping("/{sprintId}/progress")
    public ResponseEntity<Map<String, Object>> getSprintProgress(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @PathVariable Long sprintId,
            @AuthenticationPrincipal String email) {

        return ResponseEntity.ok(
                sprintService.getSprintProgress(
                        organizationId, projectId, sprintId, email));
    }
}
