
package com.devflow.devflow_backend.service;

import com.devflow.devflow_backend.dto.SprintRequest;
import com.devflow.devflow_backend.dto.SprintResponse;
import com.devflow.devflow_backend.dto.TaskResponse;
import com.devflow.devflow_backend.dto.LabelResponse;

import com.devflow.devflow_backend.entity.Organization;
import com.devflow.devflow_backend.entity.Project;
import com.devflow.devflow_backend.entity.Sprint;
import com.devflow.devflow_backend.entity.Task;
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

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.LinkedHashMap;

@Service
public class SprintService {

    private final SprintRepository sprintRepository;
    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final UserRepository userRepository;
    private final SprintTaskHistoryService sprintTaskHistoryService;

    public SprintService(
            SprintRepository sprintRepository,
            TaskRepository taskRepository,
            ProjectRepository projectRepository,
            OrganizationRepository organizationRepository,
            OrganizationMemberRepository memberRepository,
            UserRepository userRepository,
            SprintTaskHistoryService sprintTaskHistoryService) {

        this.sprintRepository = sprintRepository;
        this.taskRepository = taskRepository;
        this.projectRepository = projectRepository;
        this.organizationRepository = organizationRepository;
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
        this.sprintTaskHistoryService = sprintTaskHistoryService;
    }

    // CREATE SPRINT
    @Transactional
    public SprintResponse createSprint(
            Long organizationId,
            Long projectId,
            SprintRequest request,
            String email) {

        Project project = getAuthorizedProject(
                organizationId, projectId, email);

        validateDates(request);

        String sprintName = request.name().trim();

        if (sprintRepository.existsByNameAndProject(sprintName, project)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Sprint name already exists in this project");
        }

        Sprint sprint = new Sprint(
                sprintName,
                request.goal() == null ? null : request.goal().trim(),
                SprintStatus.PLANNED,
                request.startDate(),
                request.endDate(),
                project
        );

        return toResponse(sprintRepository.save(sprint));
    }

    // GET ALL SPRINTS
    @Transactional(readOnly = true)
    public List<SprintResponse> getSprints(
            Long organizationId,
            Long projectId,
            String email) {

        Project project = getAuthorizedProject(
                organizationId, projectId, email);

        return sprintRepository
                .findByProjectOrderByCreatedAtDesc(project)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // UPDATE SPRINT DETAILS
    @Transactional
    public SprintResponse updateSprint(
            Long organizationId,
            Long projectId,
            Long sprintId,
            SprintRequest request,
            String email) {

        Project project = getAuthorizedProject(
                organizationId, projectId, email);

        Sprint sprint = getSprint(sprintId, project);

        validateDates(request);

        String sprintName = request.name().trim();

        if (!sprint.getName().equalsIgnoreCase(sprintName)
                && sprintRepository.existsByNameAndProject(sprintName, project)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Sprint name already exists in this project");
        }

        if (sprint.getStatus() == SprintStatus.COMPLETED
                || sprint.getStatus() == SprintStatus.CANCELLED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Completed or cancelled sprints cannot be edited");
        }

        sprint.updateDetails(
                sprintName,
                request.goal() == null ? null : request.goal().trim(),
                request.startDate(),
                request.endDate()
        );

        return toResponse(sprintRepository.save(sprint));
    }

    // START SPRINT
    @Transactional
    public SprintResponse startSprint(
            Long organizationId,
            Long projectId,
            Long sprintId,
            String email) {

        Project project = getAuthorizedProject(
                organizationId, projectId, email);

        Sprint sprint = getSprint(sprintId, project);

        if (sprint.getStatus() != SprintStatus.PLANNED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only planned sprints can be started");
        }

        if (sprintRepository.existsByProjectAndStatus(
                project, SprintStatus.ACTIVE)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Another sprint is already active in this project");
        }

        if (sprint.getEndDate().isBefore(java.time.LocalDate.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot start a sprint whose end date has passed");
        }

        sprint.updateStatus(SprintStatus.ACTIVE);

        return toResponse(sprintRepository.save(sprint));
    }

    // COMPLETE SPRINT
    @Transactional
    public SprintResponse completeSprint(
            Long organizationId,
            Long projectId,
            Long sprintId,
            String email) {

        Project project = getAuthorizedProject(
                organizationId, projectId, email);

        Sprint sprint = getSprint(sprintId, project);

        if (sprint.getStatus() != SprintStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only active sprints can be completed");
        }

        sprint.updateStatus(SprintStatus.COMPLETED);

        return toResponse(sprintRepository.save(sprint));
    }

    // CANCEL SPRINT
    @Transactional
    public SprintResponse cancelSprint(
            Long organizationId,
            Long projectId,
            Long sprintId,
            String email) {

        Project project = getAuthorizedProject(
                organizationId, projectId, email);

        Sprint sprint = getSprint(sprintId, project);

        if (sprint.getStatus() == SprintStatus.COMPLETED
                || sprint.getStatus() == SprintStatus.CANCELLED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Sprint is already completed or cancelled");
        }

        sprint.updateStatus(SprintStatus.CANCELLED);

        return toResponse(sprintRepository.save(sprint));
    }

    // ASSIGN TASK TO SPRINT
    @Transactional
    public TaskResponse assignTaskToSprint(
            Long organizationId,
            Long projectId,
            Long sprintId,
            Long taskId,
            String email) {

        Project project = getAuthorizedProject(
                organizationId, projectId, email);

        Sprint sprint = getSprint(sprintId, project);

        validateSprintCanAcceptTasks(sprint);

        Task task = getActiveTask(taskId, project);

        Sprint previousSprint = task.getSprint();

        // Avoid duplicate history if task is already in this sprint.
        if (previousSprint != null
                && previousSprint.getId().equals(sprintId)) {
            return toTaskResponse(task);
        }

        // Close previous sprint membership when moving the task.
        if (previousSprint != null) {
            sprintTaskHistoryService.recordTaskRemoved(
                    previousSprint.getId(),
                    task.getId()
            );
        }

        task.assignToSprint(sprint);

        Task savedTask = taskRepository.save(task);

        // Record new sprint membership.
        sprintTaskHistoryService.recordTaskAdded(sprint, savedTask);

        return toTaskResponse(savedTask);
    }

    // REMOVE TASK FROM SPRINT
    @Transactional
    public TaskResponse removeTaskFromSprint(
            Long organizationId,
            Long projectId,
            Long sprintId,
            Long taskId,
            String email) {

        Project project = getAuthorizedProject(
                organizationId, projectId, email);

        Sprint sprint = getSprint(sprintId, project);

        Task task = getActiveTask(taskId, project);

        if (task.getSprint() == null
                || !task.getSprint().getId().equals(sprintId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Task is not assigned to this sprint");
        }

        task.assignToSprint(null);

        Task savedTask = taskRepository.save(task);

        // Record sprint membership removal.
        sprintTaskHistoryService.recordTaskRemoved(
                sprintId,
                taskId
        );

        return toTaskResponse(savedTask);
    }

    // GET ACTIVE TASKS IN SPRINT
    @Transactional(readOnly = true)
    public List<TaskResponse> getSprintTasks(
            Long organizationId,
            Long projectId,
            Long sprintId,
            String email) {

        Project project = getAuthorizedProject(
                organizationId, projectId, email);

        Sprint sprint = getSprint(sprintId, project);

        return taskRepository.findBySprintAndDeletedFalse(sprint)
                .stream()
                .map(this::toTaskResponse)
                .toList();
    }

    // GET SPRINT PROGRESS
    @Transactional(readOnly = true)
    public Map<String, Object> getSprintProgress(
            Long organizationId,
            Long projectId,
            Long sprintId,
            String email) {

        Project project = getAuthorizedProject(
                organizationId, projectId, email);

        Sprint sprint = getSprint(sprintId, project);

        long totalTasks =
                taskRepository.countBySprintAndDeletedFalse(sprint);

        long completedTasks =
                taskRepository.countBySprintAndStatusAndDeletedFalse(
                        sprint, TaskStatus.DONE);

        long inProgressTasks =
                taskRepository.countBySprintAndStatusAndDeletedFalse(
                        sprint, TaskStatus.IN_PROGRESS);

        long todoTasks =
                taskRepository.countBySprintAndStatusAndDeletedFalse(
                        sprint, TaskStatus.TODO);

        double completionPercentage = totalTasks == 0
                ? 0.0
                : (completedTasks * 100.0) / totalTasks;

        Map<String, Object> progress = new LinkedHashMap<>();

        progress.put("sprintId", sprint.getId());
        progress.put("totalTasks", totalTasks);
        progress.put("completedTasks", completedTasks);
        progress.put("inProgressTasks", inProgressTasks);
        progress.put("todoTasks", todoTasks);
        progress.put("completionPercentage",
                Math.round(completionPercentage * 100.0) / 100.0);

        return progress;
    }

    // VALIDATE SPRINT STATUS BEFORE TASK ASSIGNMENT
    private void validateSprintCanAcceptTasks(Sprint sprint) {

        if (sprint.getStatus() == SprintStatus.COMPLETED
                || sprint.getStatus() == SprintStatus.CANCELLED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot assign tasks to a completed or cancelled sprint");
        }
    }

    // GET ACTIVE TASK AND VALIDATE PROJECT
    private Task getActiveTask(Long taskId, Project project) {

        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Task not found"));

        if (task.isDeleted()
                || !task.getProject().getId().equals(project.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Active task not found in this project");
        }

        return task;
    }

    // GET AUTHORIZED PROJECT
    private Project getAuthorizedProject(
            Long organizationId,
            Long projectId,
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

        return project;
    }

    // GET SPRINT
    private Sprint getSprint(Long sprintId, Project project) {

        return sprintRepository.findByIdAndProject(sprintId, project)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Sprint not found"));
    }

    // VALIDATE DATES
    private void validateDates(SprintRequest request) {

        if (request.endDate().isBefore(request.startDate())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Sprint end date cannot be before start date");
        }
    }

    // CONVERT TASK ENTITY TO RESPONSE DTO
    private TaskResponse toTaskResponse(Task task) {

        return new TaskResponse(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.getStatus(),
                task.getPriority(),
                task.getDueDate(),
                task.getProject().getId(),

                task.getAssignedTo() != null
                        ? task.getAssignedTo().getId()
                        : null,

                task.getAssignedTo() != null
                        ? task.getAssignedTo().getFullName()
                        : null,

                task.getCreatedBy().getId(),
                task.getCreatedAt(),

                task.getLabels()
                        .stream()
                        .map(label -> new LabelResponse(
                                label.getId(),
                                label.getName(),
                                label.getColor(),
                                label.getProject().getId(),
                                label.getCreatedAt()
                        ))
                        .toList()
        );
    }

    // CONVERT SPRINT ENTITY TO RESPONSE DTO
    private SprintResponse toResponse(Sprint sprint) {

        return new SprintResponse(
                sprint.getId(),
                sprint.getName(),
                sprint.getGoal(),
                sprint.getStatus(),
                sprint.getStartDate(),
                sprint.getEndDate(),
                sprint.getProject().getId(),
                sprint.getCreatedAt()
        );
    }
}
