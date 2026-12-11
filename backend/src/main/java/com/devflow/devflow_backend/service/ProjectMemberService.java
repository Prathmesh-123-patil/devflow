
package com.devflow.devflow_backend.service;

import com.devflow.devflow_backend.dto.ProjectMemberRequest;
import com.devflow.devflow_backend.dto.ProjectMemberResponse;
import com.devflow.devflow_backend.entity.*;
import com.devflow.devflow_backend.enums.ProjectRole;
import com.devflow.devflow_backend.repository.*;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ProjectMemberService {

    private final ProjectMemberRepository projectMemberRepository;
    private final ProjectRepository projectRepository;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository organizationMemberRepository;
    private final UserRepository userRepository;

    public ProjectMemberService(
            ProjectMemberRepository projectMemberRepository,
            ProjectRepository projectRepository,
            OrganizationRepository organizationRepository,
            OrganizationMemberRepository organizationMemberRepository,
            UserRepository userRepository) {

        this.projectMemberRepository = projectMemberRepository;
        this.projectRepository = projectRepository;
        this.organizationRepository = organizationRepository;
        this.organizationMemberRepository = organizationMemberRepository;
        this.userRepository = userRepository;
    }

    // LIST PROJECT MEMBERS
    @Transactional
    public List<ProjectMemberResponse> getMembers(
            Long organizationId,
            Long projectId,
            String email) {

        Project project = getProject(organizationId, projectId);
        User requester = getUser(email);

        ensureOwnerExists(project);

        getRequesterRole(project, requester);

        return projectMemberRepository.findByProject(project)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // ADD PROJECT MEMBER
    @Transactional
    public ProjectMemberResponse addMember(
            Long organizationId,
            Long projectId,
            ProjectMemberRequest request,
            String email) {

        Project project = getProject(organizationId, projectId);
        User requester = getUser(email);

        ensureOwnerExists(project);

        ProjectRole requesterRole =
                getRequesterRole(project, requester);

        if (requesterRole != ProjectRole.OWNER
                && requesterRole != ProjectRole.ADMIN) {
            throw forbidden("Only OWNER or ADMIN can add members");
        }

        User targetUser = userRepository.findByEmail(request.email().trim())
                .orElseThrow(() -> notFound("User not found"));

        boolean organizationMember =
                organizationMemberRepository
                        .existsByOrganizationAndUser(
                                project.getOrganization(),
                                targetUser
                        );

        boolean organizationCreator =
                project.getOrganization().getCreatedBy()
                        .getId().equals(targetUser.getId());

        if (!organizationMember && !organizationCreator) {
            throw forbidden(
                    "User must belong to this organization first"
            );
        }

        if (projectMemberRepository.existsByProjectAndUser(
                project, targetUser)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "User is already a project member"
            );
        }

        ProjectRole requestedRole = request.role() == null
                ? ProjectRole.MEMBER
                : request.role();

        if (requestedRole == ProjectRole.OWNER) {
            throw badRequest("OWNER role cannot be assigned directly");
        }

        if (requesterRole == ProjectRole.ADMIN
                && requestedRole != ProjectRole.MEMBER
                && requestedRole != ProjectRole.VIEWER) {
            throw forbidden(
                    "ADMIN can only assign MEMBER or VIEWER roles"
            );
        }

        ProjectMember member = new ProjectMember(
                project,
                targetUser,
                requestedRole
        );

        return toResponse(projectMemberRepository.save(member));
    }

    // UPDATE MEMBER ROLE
    @Transactional
    public ProjectMemberResponse updateRole(
            Long organizationId,
            Long projectId,
            Long memberId,
            ProjectMemberRequest request,
            String email) {

        Project project = getProject(organizationId, projectId);
        User requester = getUser(email);

        ensureOwnerExists(project);

        ProjectRole requesterRole =
                getRequesterRole(project, requester);

        if (requesterRole != ProjectRole.OWNER
                && requesterRole != ProjectRole.ADMIN) {
            throw forbidden("Only OWNER or ADMIN can update roles");
        }

        if (request.role() == null) {
            throw badRequest("Role is required");
        }

        if (request.role() == ProjectRole.OWNER) {
            throw badRequest("OWNER role cannot be assigned directly");
        }

        ProjectMember member = projectMemberRepository.findById(memberId)
                .orElseThrow(() -> notFound("Project member not found"));

        if (!member.getProject().getId().equals(projectId)) {
            throw notFound("Project member not found");
        }

        if (member.getRole() == ProjectRole.OWNER) {
            throw forbidden("Project OWNER role cannot be changed");
        }

        if (requesterRole == ProjectRole.ADMIN
                && member.getRole() == ProjectRole.ADMIN) {
            throw forbidden("ADMIN cannot change another ADMIN's role");
        }

        if (requesterRole == ProjectRole.ADMIN
                && request.role() != ProjectRole.MEMBER
                && request.role() != ProjectRole.VIEWER) {
            throw forbidden(
                    "ADMIN can only assign MEMBER or VIEWER roles"
            );
        }

        member.updateRole(request.role());

        return toResponse(projectMemberRepository.save(member));
    }

    // REMOVE PROJECT MEMBER
    @Transactional
    public void removeMember(
            Long organizationId,
            Long projectId,
            Long memberId,
            String email) {

        Project project = getProject(organizationId, projectId);
        User requester = getUser(email);

        ensureOwnerExists(project);

        ProjectRole requesterRole =
                getRequesterRole(project, requester);

        if (requesterRole != ProjectRole.OWNER
                && requesterRole != ProjectRole.ADMIN) {
            throw forbidden("Only OWNER or ADMIN can remove members");
        }

        ProjectMember member = projectMemberRepository.findById(memberId)
                .orElseThrow(() -> notFound("Project member not found"));

        if (!member.getProject().getId().equals(projectId)) {
            throw notFound("Project member not found");
        }

        if (member.getRole() == ProjectRole.OWNER) {
            throw forbidden("Project OWNER cannot be removed");
        }

        if (requesterRole == ProjectRole.ADMIN
                && member.getRole() == ProjectRole.ADMIN) {
            throw forbidden("ADMIN cannot remove another ADMIN");
        }

        projectMemberRepository.delete(member);
    }

    // ENSURE PROJECT CREATOR IS OWNER
    private void ensureOwnerExists(Project project) {

        User creator = project.getCreatedBy();

        if (!projectMemberRepository.existsByProjectAndUser(
                project, creator)) {

            projectMemberRepository.save(
                    new ProjectMember(
                            project,
                            creator,
                            ProjectRole.OWNER
                    )
            );
        }
    }

    // GET REQUESTER'S PROJECT ROLE
    private ProjectRole getRequesterRole(
            Project project,
            User requester) {

        return projectMemberRepository
                .findByProjectAndUser(project, requester)
                .map(ProjectMember::getRole)
                .orElseThrow(() -> forbidden(
                        "You are not a member of this project"
                ));
    }

    // FIND PROJECT AND VALIDATE ORGANIZATION
    private Project getProject(
            Long organizationId,
            Long projectId) {

        organizationRepository.findById(organizationId)
                .orElseThrow(() -> notFound("Organization not found"));

        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> notFound("Project not found"));

        if (!project.getOrganization().getId()
                .equals(organizationId)) {
            throw notFound("Project not found in this organization");
        }

        return project;
    }

    private User getUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> notFound("User not found"));
    }

    private ProjectMemberResponse toResponse(ProjectMember member) {

        return new ProjectMemberResponse(
                member.getId(),
                member.getUser().getId(),
                member.getUser().getFullName(),
                member.getUser().getEmail(),
                member.getRole(),
                member.getCreatedAt()
        );
    }

    private ResponseStatusException notFound(String message) {
        return new ResponseStatusException(
                HttpStatus.NOT_FOUND, message);
    }

    private ResponseStatusException forbidden(String message) {
        return new ResponseStatusException(
                HttpStatus.FORBIDDEN, message);
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST, message);
    }
}
