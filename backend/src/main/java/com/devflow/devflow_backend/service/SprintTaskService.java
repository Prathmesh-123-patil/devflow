
package com.devflow.devflow_backend.service;

import com.devflow.devflow_backend.dto.SprintProgressResponse;
import com.devflow.devflow_backend.dto.SprintTaskResponse;
import com.devflow.devflow_backend.entity.*;
import com.devflow.devflow_backend.enums.SprintStatus;
import com.devflow.devflow_backend.enums.TaskStatus;
import com.devflow.devflow_backend.repository.*;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class SprintTaskService {

    private final SprintRepository sprintRepository;
    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final UserRepository userRepository;

    public SprintTaskService(
            SprintRepository sprintRepository,
            TaskRepository taskRepository,
            ProjectRepository projectRepository,
            OrganizationRepository organizationRepository,
            OrganizationMemberRepository memberRepository,
            UserRepository userRepository) {

        this.sprintRepository = sprintRepository;
        this.taskRepository = taskRepository;
        this.projectRepository = projectRepository;
        this.organizationRepository = organizationRepository;
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
    }

    // ADD TASK TO SPRINT
    @Transactional
    public SprintTaskResponse addTaskToSprint(
            Long organizationId,
            Long projectId,
            Long sprintId,
            Long taskId,
            String email) {

        Sprint sprint = getAuthorizedSprint(
                organizationId, projectId, sprintId, email);

        if (sprint.getStatus() != SprintStatus.PLANNED
                && sprint.getStatus() != SprintStatus.ACTIVE) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Tasks can only be added to planned or active sprints");
        }

        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Task not found"));

        // Reject soft-deleted tasks
        if (task.isDeleted()
                || !task.getProject().getId().equals(projectId)) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Active task not found in this project");
        }

        if (task.getSprint() != null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Task is already assigned to a sprint");
        }

        task.assignToSprint(sprint);

        Task savedTask = taskRepository.save(task);

        return toResponse(savedTask);
    }

    // REMOVE TASK FROM SPRINT
    @Transactional
    public void removeTaskFromSprint(
            Long organizationId,
            Long projectId,
            Long sprintId,
            Long taskId,
            String email) {

        Sprint sprint = getAuthorizedSprint(
                organizationId, projectId, sprintId, email);

        if (sprint.getStatus() != SprintStatus.PLANNED
                && sprint.getStatus() != SprintStatus.ACTIVE) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Tasks cannot be removed from completed or cancelled sprints");
        }

        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Task not found"));

        if (task.isDeleted()
                || !task.getProject().getId().equals(projectId)
                || task.getSprint() == null
                || !task.getSprint().getId().equals(sprintId)) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Active task not found in this sprint");
        }

        task.assignToSprint(null);
        taskRepository.save(task);
    }

    // GET ALL ACTIVE SPRINT TASKS
    @Transactional(readOnly = true)
    public List<SprintTaskResponse> getSprintTasks(
            Long organizationId,
            Long projectId,
            Long sprintId,
            String email) {

        Sprint sprint = getAuthorizedSprint(
                organizationId, projectId, sprintId, email);

        return taskRepository.findBySprintAndDeletedFalse(sprint)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // GET SPRINT PROGRESS
    @Transactional(readOnly = true)
    public SprintProgressResponse getSprintProgress(
            Long organizationId,
            Long projectId,
            Long sprintId,
            String email) {

        Sprint sprint = getAuthorizedSprint(
                organizationId, projectId, sprintId, email);

        long totalTasks =
                taskRepository.countBySprintAndDeletedFalse(sprint);

        long completedTasks =
                taskRepository.countBySprintAndStatusAndDeletedFalse(
                        sprint, TaskStatus.DONE);

        long pendingTasks = totalTasks - completedTasks;

        double progress = totalTasks == 0
                ? 0.0
                : (completedTasks * 100.0) / totalTasks;

        return new SprintProgressResponse(
                sprint.getId(),
                sprint.getName(),
                totalTasks,
                completedTasks,
                pendingTasks,
                Math.round(progress * 100.0) / 100.0
        );
    }

    // VERIFY SPRINT AND ORGANIZATION ACCESS
    private Sprint getAuthorizedSprint(
            Long organizationId,
            Long projectId,
            Long sprintId,
            String email) {

        Organization organization = organizationRepository
                .findById(organizationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Organization not found"));

        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Project not found"));

        if (!project.getOrganization().getId().equals(organizationId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Project not found in this organization");
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));

        boolean isCreator = organization.getCreatedBy()
                .getId().equals(user.getId());

        boolean isMember = memberRepository
                .existsByOrganizationAndUser(organization, user);

        if (!isCreator && !isMember) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not a member of this organization");
        }

        return sprintRepository.findByIdAndProject(sprintId, project)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Sprint not found"));
    }

    // CONVERT TASK TO RESPONSE
    private SprintTaskResponse toResponse(Task task) {

        return new SprintTaskResponse(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.getStatus(),
                task.getPriority(),
                task.getDueDate(),
                task.getAssignedTo() == null
                        ? null : task.getAssignedTo().getId(),
                task.getAssignedTo() == null
                        ? null : task.getAssignedTo().getFullName(),
                task.getSprint() == null
                        ? null : task.getSprint().getId()
        );
    }
}
