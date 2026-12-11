
package com.devflow.devflow_backend.controller;

import com.devflow.devflow_backend.dto.TaskRequest;
import com.devflow.devflow_backend.dto.TaskResponse;
import com.devflow.devflow_backend.dto.TaskActivityResponse;
import com.devflow.devflow_backend.dto.DeletedTaskResponse;

import com.devflow.devflow_backend.service.TaskService;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/organizations/{organizationId}/projects/{projectId}/tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    // CREATE TASK
    @PostMapping
    public ResponseEntity<TaskResponse> createTask(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @Valid @RequestBody TaskRequest request,
            @AuthenticationPrincipal String email) {

        TaskResponse response = taskService.createTask(
                organizationId, projectId, request, email
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // GET ALL ACTIVE TASKS
    @GetMapping
    public ResponseEntity<List<TaskResponse>> getTasks(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @AuthenticationPrincipal String email) {

        List<TaskResponse> tasks = taskService.getTasks(
                organizationId, projectId, email
        );

        return ResponseEntity.ok(tasks);
    }

    // SEARCH, FILTER, SORT AND PAGINATE TASKS
    @GetMapping("/search")
    public ResponseEntity<Page<TaskResponse>> searchTasks(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,

            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) Long assigneeId,
            @RequestParam(defaultValue = "false") boolean unassigned,
            @RequestParam(required = false) Long labelId,

            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,

            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction,

            @AuthenticationPrincipal String email) {

        Page<TaskResponse> tasks = taskService.searchTasks(
                organizationId,
                projectId,
                search,
                status,
                priority,
                assigneeId,
                unassigned,
                labelId,
                page,
                size,
                sortBy,
                direction,
                email
        );

        return ResponseEntity.ok(tasks);
    }

    // GET DELETED TASKS (TRASH)
    @GetMapping("/trash")
    public ResponseEntity<List<DeletedTaskResponse>> getDeletedTasks(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @AuthenticationPrincipal String email) {

        List<DeletedTaskResponse> tasks = taskService.getDeletedTasks(
                organizationId, projectId, email
        );

        return ResponseEntity.ok(tasks);
    }

    // UPDATE TASK
    @PutMapping("/{taskId}")
    public ResponseEntity<TaskResponse> updateTask(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @Valid @RequestBody TaskRequest request,
            @AuthenticationPrincipal String email) {

        TaskResponse response = taskService.updateTask(
                organizationId, projectId, taskId, request, email
        );

        return ResponseEntity.ok(response);
    }

    // SOFT DELETE TASK
    @DeleteMapping("/{taskId}")
    public ResponseEntity<Void> deleteTask(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @AuthenticationPrincipal String email) {

        taskService.deleteTask(
                organizationId, projectId, taskId, email
        );

        return ResponseEntity.noContent().build();
    }

    // RESTORE DELETED TASK
    @PostMapping("/{taskId}/restore")
    public ResponseEntity<TaskResponse> restoreTask(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @AuthenticationPrincipal String email) {

        TaskResponse response = taskService.restoreTask(
                organizationId, projectId, taskId, email
        );

        return ResponseEntity.ok(response);
    }

    // GET TASK ACTIVITY HISTORY
    @GetMapping("/{taskId}/activities")
    public ResponseEntity<List<TaskActivityResponse>> getTaskActivities(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @AuthenticationPrincipal String email) {

        List<TaskActivityResponse> activities =
                taskService.getTaskActivities(
                        organizationId, projectId, taskId, email
                );

        return ResponseEntity.ok(activities);
    }

    // PERMANENTLY DELETE TASK FROM TRASH
    @DeleteMapping("/{taskId}/permanent")
    public ResponseEntity<Void> permanentlyDeleteTask(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @AuthenticationPrincipal String email) {

        taskService.permanentlyDeleteTask(
                organizationId, projectId, taskId, email
        );

        return ResponseEntity.noContent().build();
    }
}
