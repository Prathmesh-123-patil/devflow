
package com.devflow.devflow_backend.service;

import com.devflow.devflow_backend.dto.ProjectDashboardResponse;
import com.devflow.devflow_backend.entity.Organization;
import com.devflow.devflow_backend.entity.Project;
import com.devflow.devflow_backend.entity.Sprint;
import com.devflow.devflow_backend.entity.User;
import com.devflow.devflow_backend.enums.SprintStatus;
import com.devflow.devflow_backend.enums.TaskStatus;
import com.devflow.devflow_backend.repository.OrganizationMemberRepository;
import com.devflow.devflow_backend.repository.OrganizationRepository;
import com.devflow.devflow_backend.repository.ProjectRepository;
import com.devflow.devflow_backend.repository.SprintRepository;
import com.devflow.devflow_backend.repository.TaskRepository;
import com.devflow.devflow_backend.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ProjectDashboardService {

    private final TaskRepository taskRepository;
    private final SprintRepository sprintRepository;
    private final ProjectRepository projectRepository;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final UserRepository userRepository;

    public ProjectDashboardService(
            TaskRepository taskRepository,
            SprintRepository sprintRepository,
            ProjectRepository projectRepository,
            OrganizationRepository organizationRepository,
            OrganizationMemberRepository memberRepository,
            UserRepository userRepository) {

        this.taskRepository = taskRepository;
        this.sprintRepository = sprintRepository;
        this.projectRepository = projectRepository;
        this.organizationRepository = organizationRepository;
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public ProjectDashboardResponse getDashboard(
            Long organizationId,
            Long projectId,
            String email) {

        Organization organization = organizationRepository
                .findById(organizationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Organization not found"
                ));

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

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"
                ));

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

        Long id = project.getId();

        long total = taskRepository
                .countByProjectIdAndDeletedFalse(id);

        long todo = count(id, TaskStatus.TODO);
        long inProgress = count(id, TaskStatus.IN_PROGRESS);
        long inReview = count(id, TaskStatus.IN_REVIEW);
        long completed = count(id, TaskStatus.DONE);
        long blocked = count(id, TaskStatus.BLOCKED);

        LocalDate today = LocalDate.now(
                ZoneId.of("Asia/Kolkata")
        );

        long overdue = taskRepository
                .countByProjectIdAndDueDateBeforeAndStatusNotAndDeletedFalse(
                        id,
                        today,
                        TaskStatus.DONE
                );

        double completionPercentage = percentage(completed, total);

        Map<String, Long> distribution = new LinkedHashMap<>();

        distribution.put("TODO", todo);
        distribution.put("IN_PROGRESS", inProgress);
        distribution.put("IN_REVIEW", inReview);
        distribution.put("DONE", completed);
        distribution.put("BLOCKED", blocked);

        List<ProjectDashboardResponse.SprintProgressResponse> sprintProgress =
                sprintRepository
                        .findByProjectOrderByCreatedAtDesc(project)
                        .stream()
                        .map(this::buildSprintProgress)
                        .toList();

        return new ProjectDashboardResponse(
                project.getId(),
                project.getName(),
                total,
                todo,
                inProgress,
                inReview,
                completed,
                blocked,
                overdue,
                completionPercentage,
                distribution,
                sprintProgress
        );
    }

    private long count(Long projectId, TaskStatus status) {
        return taskRepository
                .countByProjectIdAndStatusAndDeletedFalse(
                        projectId,
                        status
                );
    }

    private ProjectDashboardResponse.SprintProgressResponse
    buildSprintProgress(Sprint sprint) {

        long total = taskRepository
                .countBySprintAndDeletedFalse(sprint);

        long completed = taskRepository
                .countBySprintAndStatusAndDeletedFalse(
                        sprint,
                        TaskStatus.DONE
                );

        return new ProjectDashboardResponse.SprintProgressResponse(
                sprint.getId(),
                sprint.getName(),
                sprint.getStatus().name(),
                sprint.getStartDate(),
                sprint.getEndDate(),
                total,
                completed,
                percentage(completed, total)
        );
    }

    private double percentage(long completed, long total) {

        if (total == 0) {
            return 0.0;
        }

        return Math.round(
                (completed * 10000.0) / total
        ) / 100.0;
    }
}
