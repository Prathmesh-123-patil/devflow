
package com.devflow.devflow_backend.controller;

import com.devflow.devflow_backend.dto.ProjectMemberRequest;
import com.devflow.devflow_backend.dto.ProjectMemberResponse;
import com.devflow.devflow_backend.service.ProjectMemberService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(
        "/api/organizations/{organizationId}/projects/{projectId}/members"
)
public class ProjectMemberController {

    private final ProjectMemberService projectMemberService;

    public ProjectMemberController(
            ProjectMemberService projectMemberService) {
        this.projectMemberService = projectMemberService;
    }

    // GET ALL PROJECT MEMBERS
    @GetMapping
    public List<ProjectMemberResponse> getMembers(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            Authentication authentication) {

        return projectMemberService.getMembers(
                organizationId,
                projectId,
                authentication.getName()
        );
    }

    // ADD PROJECT MEMBER
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectMemberResponse addMember(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @Valid @RequestBody ProjectMemberRequest request,
            Authentication authentication) {

        return projectMemberService.addMember(
                organizationId,
                projectId,
                request,
                authentication.getName()
        );
    }

    // UPDATE MEMBER ROLE
    @PatchMapping("/{memberId}/role")
    public ProjectMemberResponse updateRole(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @PathVariable Long memberId,
            @Valid @RequestBody ProjectMemberRequest request,
            Authentication authentication) {

        return projectMemberService.updateRole(
                organizationId,
                projectId,
                memberId,
                request,
                authentication.getName()
        );
    }

    // REMOVE PROJECT MEMBER
    @DeleteMapping("/{memberId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeMember(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @PathVariable Long memberId,
            Authentication authentication) {

        projectMemberService.removeMember(
                organizationId,
                projectId,
                memberId,
                authentication.getName()
        );
    }
}
