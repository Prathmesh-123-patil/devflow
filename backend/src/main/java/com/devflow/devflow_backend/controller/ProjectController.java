
package com.devflow.devflow_backend.controller;

import com.devflow.devflow_backend.dto.ProjectRequest;
import com.devflow.devflow_backend.dto.ProjectResponse;
import com.devflow.devflow_backend.service.ProjectService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/organizations/{organizationId}/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    // CREATE PROJECT
    @PostMapping
    public ResponseEntity<ProjectResponse> createProject(
            @PathVariable Long organizationId,
            @Valid @RequestBody ProjectRequest request,
            @AuthenticationPrincipal String email) {

        ProjectResponse response = projectService.createProject(
                organizationId,
                request,
                email
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // GET ALL PROJECTS
    @GetMapping
    public ResponseEntity<List<ProjectResponse>> getProjects(
            @PathVariable Long organizationId,
            @AuthenticationPrincipal String email) {

        List<ProjectResponse> projects =
                projectService.getProjects(organizationId, email);

        return ResponseEntity.ok(projects);
    }

    // UPDATE PROJECT
    @PutMapping("/{projectId}")
    public ResponseEntity<ProjectResponse> updateProject(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @Valid @RequestBody ProjectRequest request,
            @AuthenticationPrincipal String email) {

        ProjectResponse response = projectService.updateProject(
                organizationId,
                projectId,
                request,
                email
        );

        return ResponseEntity.ok(response);
    }

    // DELETE PROJECT
    @DeleteMapping("/{projectId}")
    public ResponseEntity<Void> deleteProject(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @AuthenticationPrincipal String email) {

        projectService.deleteProject(
                organizationId,
                projectId,
                email
        );

        return ResponseEntity.noContent().build();
    }
}