
package com.devflow.devflow_backend.service;

import com.devflow.devflow_backend.dto.ProjectRequest;
import com.devflow.devflow_backend.dto.ProjectResponse;
import com.devflow.devflow_backend.entity.Organization;
import com.devflow.devflow_backend.entity.Project;
import com.devflow.devflow_backend.entity.User;
import com.devflow.devflow_backend.enums.ProjectStatus;
import com.devflow.devflow_backend.repository.OrganizationMemberRepository;
import com.devflow.devflow_backend.repository.OrganizationRepository;
import com.devflow.devflow_backend.repository.ProjectRepository;
import com.devflow.devflow_backend.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@Service
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final UserRepository userRepository;

    public ProjectService(
            ProjectRepository projectRepository,
            OrganizationRepository organizationRepository,
            OrganizationMemberRepository memberRepository,
            UserRepository userRepository) {

        this.projectRepository = projectRepository;
        this.organizationRepository = organizationRepository;
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
    }

    // CREATE PROJECT
    @Transactional
    public ProjectResponse createProject(
            Long organizationId,
            ProjectRequest request,
            String email) {

        Organization organization = organizationRepository
                .findById(organizationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Organization not found"));

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));

        checkOrganizationMembership(organization, user);

        validateDates(request);

        String projectName = request.name().trim();

        if (projectRepository.existsByNameAndOrganization(
                projectName, organization)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Project name already exists in this organization");
        }

        ProjectStatus status = parseStatus(request.status());

        Project project = new Project(
                projectName,
                request.description(),
                status,
                request.startDate(),
                request.dueDate(),
                organization,
                user
        );

        Project saved = projectRepository.save(project);

        return toResponse(saved);
    }

    // GET ALL PROJECTS
    @Transactional(readOnly = true)
    public List<ProjectResponse> getProjects(
            Long organizationId,
            String email) {

        Organization organization = organizationRepository
                .findById(organizationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Organization not found"));

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));

        checkOrganizationMembership(organization, user);

        return projectRepository.findByOrganization(organization)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // UPDATE PROJECT
    @Transactional
    public ProjectResponse updateProject(
            Long organizationId,
            Long projectId,
            ProjectRequest request,
            String email) {

        Organization organization = organizationRepository
                .findById(organizationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Organization not found"));

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));

        checkOrganizationMembership(organization, user);

        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Project not found"));

        if (!project.getOrganization().getId().equals(organizationId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Project not found in this organization");
        }

        validateDates(request);

        ProjectStatus status = parseStatus(request.status());

        String projectName = request.name().trim();

        project.updateDetails(
                projectName,
                request.description(),
                status,
                request.startDate(),
                request.dueDate()
        );

        Project updated = projectRepository.save(project);

        return toResponse(updated);
    }
    // DELETE PROJECT
    @Transactional
    public void deleteProject(
            Long organizationId,
            Long projectId,
            String email) {

        Organization organization = organizationRepository
                .findById(organizationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Organization not found"));

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));

        checkOrganizationMembership(organization, user);

        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Project not found"));

        if (!project.getOrganization().getId().equals(organizationId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Project not found in this organization");
        }

        projectRepository.delete(project);
    }

    // CHECK ORGANIZATION MEMBERSHIP
    private void checkOrganizationMembership(
            Organization organization,
            User user) {

        boolean isCreator = organization.getCreatedBy()
                .getId().equals(user.getId());

        boolean isMember = memberRepository
                .existsByOrganizationAndUser(organization, user);

        if (!isCreator && !isMember) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not a member of this organization");
        }
    }

    // VALIDATE PROJECT DATES
    private void validateDates(ProjectRequest request) {

        if (request.dueDate().isBefore(request.startDate())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Due date cannot be before start date");
        }
    }

    // CONVERT STRING TO PROJECT STATUS
    private ProjectStatus parseStatus(String status) {

        try {
            return ProjectStatus.valueOf(
                    status.trim().toUpperCase(Locale.ROOT));

        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid project status");
        }
    }

    // CONVERT PROJECT ENTITY TO RESPONSE DTO
    private ProjectResponse toResponse(Project project) {

        return new ProjectResponse(
                project.getId(),
                project.getName(),
                project.getDescription(),
                project.getStatus(),
                project.getStartDate(),
                project.getDueDate(),
                project.getOrganization().getId(),
                project.getCreatedBy().getId(),
                project.getCreatedAt()
        );
    }
}
