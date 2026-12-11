
package com.devflow.devflow_backend.service;

import com.devflow.devflow_backend.dto.ProjectActivityResponse;
import com.devflow.devflow_backend.entity.Organization;
import com.devflow.devflow_backend.entity.Project;
import com.devflow.devflow_backend.entity.Task;
import com.devflow.devflow_backend.entity.TaskActivity;
import com.devflow.devflow_backend.entity.User;

import com.devflow.devflow_backend.repository.TaskActivityRepository;
import com.devflow.devflow_backend.repository.ProjectRepository;
import com.devflow.devflow_backend.repository.OrganizationRepository;
import com.devflow.devflow_backend.repository.OrganizationMemberRepository;
import com.devflow.devflow_backend.repository.UserRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class TaskActivityService {

    private final TaskActivityRepository taskActivityRepository;
    private final ProjectRepository projectRepository;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final UserRepository userRepository;

    public TaskActivityService(
            TaskActivityRepository taskActivityRepository,
            ProjectRepository projectRepository,
            OrganizationRepository organizationRepository,
            OrganizationMemberRepository memberRepository,
            UserRepository userRepository) {

        this.taskActivityRepository = taskActivityRepository;
        this.projectRepository = projectRepository;
        this.organizationRepository = organizationRepository;
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
    }

    // RECORD A TASK ACTIVITY
    @Transactional
    public TaskActivity recordActivity(
            Task task,
            User performedBy,
            String action,
            String description) {

        TaskActivity activity = new TaskActivity(
                task,
                performedBy,
                action,
                description
        );

        return taskActivityRepository.save(activity);
    }

    // GET ALL ACTIVITIES OF A TASK
    @Transactional(readOnly = true)
    public List<TaskActivity> getTaskActivities(Long taskId) {

        return taskActivityRepository
                .findByTaskIdOrderByCreatedAtDesc(taskId);
    }

    // GET PROJECT-WIDE ACTIVITY FEED
    @Transactional(readOnly = true)
    public Page<ProjectActivityResponse> getProjectActivities(
            Long organizationId,
            Long projectId,
            String email,
            Pageable pageable) {

        // Validate organization
        Organization organization = organizationRepository
                .findById(organizationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Organization not found"
                ));

        // Validate project
        Project project = projectRepository
                .findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Project not found"
                ));

        if (!project.getOrganization().getId()
                .equals(organization.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Project not found in organization"
            );
        }

        // Validate user
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"
                ));

        // Validate organization membership
        boolean isCreator = organization.getCreatedBy()
                .getId().equals(user.getId());

        boolean isMember = memberRepository
                .existsByOrganizationAndUser(organization, user);

        if (!isCreator && !isMember) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not a member of this organization"
            );
        }

        // Fetch project activities with pagination
        Page<TaskActivity> activities =
                taskActivityRepository
                        .findByTask_Project_IdOrderByCreatedAtDesc(
                                projectId,
                                pageable
                        );

        // Convert entities into response DTOs
        return activities.map(activity ->
                new ProjectActivityResponse(
                        activity.getId(),
                        activity.getTask().getId(),
                        activity.getTask().getTitle(),
                        activity.getAction(),
                        activity.getDescription(),
                        activity.getPerformedBy().getId(),
                        activity.getPerformedBy().getFullName(),
                        activity.getCreatedAt()
                )
        );
    }
}
