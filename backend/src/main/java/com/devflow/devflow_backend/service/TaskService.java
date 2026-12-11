
package com.devflow.devflow_backend.service;

import com.devflow.devflow_backend.dto.TaskRequest;
import com.devflow.devflow_backend.dto.TaskResponse;
import com.devflow.devflow_backend.dto.TaskActivityResponse;
import com.devflow.devflow_backend.dto.DeletedTaskResponse;
import com.devflow.devflow_backend.dto.LabelResponse;

import com.devflow.devflow_backend.entity.Organization;
import com.devflow.devflow_backend.entity.Project;
import com.devflow.devflow_backend.entity.Task;
import com.devflow.devflow_backend.entity.User;
import com.devflow.devflow_backend.entity.Label;
import com.devflow.devflow_backend.entity.TaskAttachment;
import com.devflow.devflow_backend.entity.TaskComment;
import com.devflow.devflow_backend.entity.TaskActivity;
import com.devflow.devflow_backend.entity.TaskDependency;

import com.devflow.devflow_backend.enums.TaskPriority;
import com.devflow.devflow_backend.enums.TaskStatus;

import com.devflow.devflow_backend.repository.OrganizationMemberRepository;
import com.devflow.devflow_backend.repository.OrganizationRepository;
import com.devflow.devflow_backend.repository.ProjectRepository;
import com.devflow.devflow_backend.repository.TaskRepository;
import com.devflow.devflow_backend.repository.UserRepository;
import com.devflow.devflow_backend.repository.LabelRepository;
import com.devflow.devflow_backend.repository.TaskAttachmentRepository;
import com.devflow.devflow_backend.repository.TaskCommentRepository;
import com.devflow.devflow_backend.repository.TaskActivityRepository;
import com.devflow.devflow_backend.repository.TaskDependencyRepository;

import com.devflow.devflow_backend.specification.TaskSpecification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.HashSet;

@Service
public class TaskService {

    private static final Logger logger =
            LoggerFactory.getLogger(TaskService.class);

    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final TaskActivityService taskActivityService;
    private final TaskStatusHistoryService taskStatusHistoryService;

    private final TaskAttachmentRepository attachmentRepository;
    private final TaskCommentRepository commentRepository;
    private final TaskActivityRepository activityRepository;
    private final FileStorageService fileStorageService;
    private final TaskDependencyRepository dependencyRepository;
    private final ProjectAccessService projectAccessService;
    private final LabelRepository labelRepository;

    public TaskService(
            TaskRepository taskRepository,
            ProjectRepository projectRepository,
            OrganizationRepository memberOrganizationRepository,
            OrganizationMemberRepository memberRepository,
            UserRepository userRepository,
            NotificationService notificationService,
            TaskActivityService taskActivityService,
            TaskAttachmentRepository attachmentRepository,
            TaskCommentRepository commentRepository,
            TaskActivityRepository activityRepository,
            FileStorageService fileStorageService,
            TaskDependencyRepository dependencyRepository,
            ProjectAccessService projectAccessService,
            LabelRepository labelRepository,
            TaskStatusHistoryService taskStatusHistoryService) {

        this.taskRepository = taskRepository;
        this.projectRepository = projectRepository;
        this.organizationRepository = memberOrganizationRepository;
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.taskActivityService = taskActivityService;
        this.taskStatusHistoryService = taskStatusHistoryService;
        this.attachmentRepository = attachmentRepository;
        this.commentRepository = commentRepository;
        this.activityRepository = activityRepository;
        this.fileStorageService = fileStorageService;
        this.dependencyRepository = dependencyRepository;
        this.projectAccessService = projectAccessService;
        this.labelRepository = labelRepository;
    }

    // CREATE TASK
    @Transactional
    public TaskResponse createTask(
            Long organizationId,
            Long projectId,
            TaskRequest request,
            String email) {

        Project project = getProject(organizationId, projectId);
        User creator = getUser(email);

        projectAccessService.checkWriteAccess(project, creator);

        String title = request.title().trim();

        if (taskRepository.existsByTitleAndProjectAndDeletedFalse(title, project)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Task title already exists in this project");
        }

        TaskStatus status = parseStatus(request.status());
        TaskPriority priority = parsePriority(request.priority());

        User assignedTo = getAssignedUser(
                request.assignedTo(), project.getOrganization());

        Task task = new Task(
                title,
                request.description(),
                status,
                priority,
                request.dueDate(),
                project,
                assignedTo,
                creator
        );

        task.getLabels().addAll(
                getTaskLabels(request.labelIds(), project)
        );

        Task savedTask = taskRepository.save(task);

        // RECORD INITIAL TASK STATUS
        taskStatusHistoryService.recordStatusChange(
                savedTask,
                null,
                status,
                creator
        );

        taskActivityService.recordActivity(
                savedTask,
                creator,
                "TASK_CREATED",
                "Task created: " + title
        );

        if (assignedTo != null) {

            notificationService.createNotification(
                    assignedTo,
                    "You have been assigned a new task: " + title,
                    "TASK_ASSIGNED"
            );

            taskActivityService.recordActivity(
                    savedTask,
                    creator,
                    "TASK_ASSIGNED",
                    "Task assigned to " + assignedTo.getFullName()
            );
        }

        return toResponse(savedTask);
    }

    // GET ALL ACTIVE TASKS
    @Transactional(readOnly = true)
    public List<TaskResponse> getTasks(
            Long organizationId,
            Long projectId,
            String email) {

        Project project = getProject(organizationId, projectId);
        User user = getUser(email);

        projectAccessService.checkReadAccess(project, user);

        return taskRepository.findByProjectAndDeletedFalse(project)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // SEARCH, FILTER, SORT AND PAGINATE ACTIVE TASKS
    @Transactional(readOnly = true)
    public Page<TaskResponse> searchTasks(
            Long organizationId,
            Long projectId,
            String search,
            String status,
            String priority,
            Long assigneeId,
            boolean unassigned,
            Long labelId,
            int page,
            int size,
            String sortBy,
            String direction,
            String email) {

        Project project = getProject(organizationId, projectId);
        User user = getUser(email);

        projectAccessService.checkReadAccess(project, user);

        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid pagination values. Page must be >= 0 and size must be between 1 and 100."
            );
        }

        if (assigneeId != null && unassigned) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot filter by assigned user and unassigned at the same time"
            );
        }

        TaskStatus taskStatus =
                (status == null || status.isBlank())
                        ? null
                        : parseStatus(status);

        TaskPriority taskPriority =
                (priority == null || priority.isBlank())
                        ? null
                        : parsePriority(priority);

        if (assigneeId != null) {
            getAssignedUser(assigneeId, project.getOrganization());
        }

        String requestedSort = sortBy == null || sortBy.isBlank()
                ? "createdAt"
                : sortBy;

        String sortField = switch (requestedSort) {
            case "title" -> "title";
            case "dueDate" -> "dueDate";
            case "priority" -> "priority";
            case "status" -> "status";
            case "createdAt" -> "createdAt";
            default -> throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid sort field"
            );
        };

        Sort.Direction sortDirection;

        try {
            sortDirection = Sort.Direction.fromString(
                    direction == null || direction.isBlank()
                            ? "desc"
                            : direction
            );
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid sort direction. Use asc or desc."
            );
        }

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(sortDirection, sortField)
        );

        Specification<Task> specification =
                TaskSpecification.hasProject(projectId)
                        .and(TaskSpecification.isActive())
                        .and(TaskSpecification.search(search))
                        .and(TaskSpecification.hasStatus(taskStatus))
                        .and(TaskSpecification.hasPriority(taskPriority))
                        .and(TaskSpecification.hasAssignee(assigneeId))
                        .and(TaskSpecification.isUnassigned(unassigned))
                        .and(TaskSpecification.hasLabel(labelId));

        return taskRepository.findAll(specification, pageable)
                .map(this::toResponse);
    }

    // GET ALL DELETED TASKS
    @Transactional(readOnly = true)
    public List<DeletedTaskResponse> getDeletedTasks(
            Long organizationId,
            Long projectId,
            String email) {

        Project project = getProject(organizationId, projectId);
        User user = getUser(email);

        projectAccessService.checkReadAccess(project, user);

        return taskRepository.findByProjectAndDeletedTrue(project)
                .stream()
                .map(task -> new DeletedTaskResponse(
                        task.getId(),
                        task.getTitle(),
                        task.getDescription(),
                        task.getStatus(),
                        task.getPriority(),
                        task.getDueDate(),
                        task.getProject().getId(),
                        task.getAssignedTo() != null
                                ? task.getAssignedTo().getId() : null,
                        task.getAssignedTo() != null
                                ? task.getAssignedTo().getFullName() : null,
                        task.getCreatedBy().getId(),
                        task.getCreatedAt(),
                        task.getDeletedAt(),
                        task.getDeletedBy() != null
                                ? task.getDeletedBy().getId() : null,
                        task.getDeletedBy() != null
                                ? task.getDeletedBy().getFullName() : null
                ))
                .toList();
    }

    // UPDATE TASK
    @Transactional
    public TaskResponse updateTask(
            Long organizationId,
            Long projectId,
            Long taskId,
            TaskRequest request,
            String email) {

        Project project = getProject(organizationId, projectId);
        User user = getUser(email);

        projectAccessService.checkWriteAccess(project, user);

        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Task not found"));

        if (!task.getProject().getId().equals(projectId)
                || task.isDeleted()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Task not found");
        }

        TaskStatus previousStatus = task.getStatus();
        TaskPriority previousPriority = task.getPriority();
        User previousAssignee = task.getAssignedTo();

        TaskStatus status = parseStatus(request.status());
        TaskPriority priority = parsePriority(request.priority());

        if (status == TaskStatus.IN_PROGRESS) {

            List<TaskDependency> dependencies =
                    dependencyRepository.findByTask(task);

            for (TaskDependency dependency : dependencies) {

                Task prerequisite = dependency.getDependsOnTask();

                if (prerequisite.getStatus() != TaskStatus.DONE) {

                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Cannot start this task. Prerequisite task '"
                                    + prerequisite.getTitle()
                                    + "' is not completed."
                    );
                }
            }
        }

        User assignedTo = getAssignedUser(
                request.assignedTo(), project.getOrganization());

        boolean assignmentChanged =
                (previousAssignee == null && assignedTo != null)
                        || (previousAssignee != null && assignedTo == null)
                        || (previousAssignee != null && assignedTo != null
                        && !previousAssignee.getId().equals(assignedTo.getId()));

        boolean statusChanged = previousStatus != status;
        boolean priorityChanged = previousPriority != priority;

        task.updateDetails(
                request.title().trim(),
                request.description(),
                status,
                priority,
                request.dueDate(),
                assignedTo
        );

        if (request.labelIds() != null) {

            task.clearLabels();

            task.getLabels().addAll(
                    getTaskLabels(request.labelIds(), project)
            );
        }

        Task updatedTask = taskRepository.save(task);

        // ASSIGNMENT NOTIFICATION AND ACTIVITY
        if (assignmentChanged) {

            if (assignedTo != null) {

                notificationService.createNotification(
                        assignedTo,
                        "You have been assigned to task: "
                                + updatedTask.getTitle(),
                        "TASK_ASSIGNED"
                );

                String action = previousAssignee == null
                        ? "TASK_ASSIGNED"
                        : "TASK_REASSIGNED";

                String description = previousAssignee == null
                        ? "Task assigned to " + assignedTo.getFullName()
                        : "Task reassigned from "
                        + previousAssignee.getFullName()
                        + " to " + assignedTo.getFullName();

                taskActivityService.recordActivity(
                        updatedTask,
                        user,
                        action,
                        description
                );

            } else {

                taskActivityService.recordActivity(
                        updatedTask,
                        user,
                        "TASK_UNASSIGNED",
                        "Task unassigned from "
                                + previousAssignee.getFullName()
                );
            }
        }

        // STATUS CHANGE NOTIFICATION, ACTIVITY AND HISTORY
        if (statusChanged) {

            if (assignedTo != null) {
                notificationService.createNotification(
                        assignedTo,
                        "Task status changed from "
                                + previousStatus + " to " + status
                                + ": " + updatedTask.getTitle(),
                        "TASK_STATUS_CHANGED"
                );
            }

            taskActivityService.recordActivity(
                    updatedTask,
                    user,
                    "STATUS_CHANGED",
                    "Task status changed from "
                            + previousStatus + " to " + status
            );

            // RECORD STATUS TRANSITION FOR BURNDOWN CHART
            taskStatusHistoryService.recordStatusChange(
                    updatedTask,
                    previousStatus,
                    status,
                    user
            );
        }

        // PRIORITY CHANGE ACTIVITY
        if (priorityChanged) {

            taskActivityService.recordActivity(
                    updatedTask,
                    user,
                    "PRIORITY_CHANGED",
                    "Task priority changed from "
                            + previousPriority + " to " + priority
            );
        }

        return toResponse(updatedTask);
    }

    // SOFT DELETE TASK
    @Transactional
    public void deleteTask(
            Long organizationId,
            Long projectId,
            Long taskId,
            String email) {

        Project project = getProject(organizationId, projectId);
        User user = getUser(email);

        projectAccessService.checkAdminAccess(project, user);

        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Task not found"));

        if (!task.getProject().getId().equals(projectId)
                || task.isDeleted()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Task not found");
        }

        String taskTitle = task.getTitle();

        task.softDelete(user);

        taskRepository.save(task);

        taskActivityService.recordActivity(
                task,
                user,
                "TASK_DELETED",
                "Task deleted: " + taskTitle
        );
    }

    // RESTORE DELETED TASK
    @Transactional
    public TaskResponse restoreTask(
            Long organizationId,
            Long projectId,
            Long taskId,
            String email) {

        Project project = getProject(organizationId, projectId);
        User user = getUser(email);

        projectAccessService.checkAdminAccess(project, user);

        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Task not found"));

        if (!task.getProject().getId().equals(projectId)
                || !task.isDeleted()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Deleted task not found");
        }

        task.restore();

        Task restoredTask = taskRepository.save(task);

        taskActivityService.recordActivity(
                restoredTask,
                user,
                "TASK_RESTORED",
                "Task restored: " + restoredTask.getTitle()
        );

        return toResponse(restoredTask);
    }

    // GET TASK ACTIVITY HISTORY
    @Transactional(readOnly = true)
    public List<TaskActivityResponse> getTaskActivities(
            Long organizationId,
            Long projectId,
            Long taskId,
            String email) {

        Project project = getProject(organizationId, projectId);
        User user = getUser(email);

        projectAccessService.checkReadAccess(project, user);

        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Task not found"));

        if (!task.getProject().getId().equals(projectId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Task not found in this project");
        }

        return taskActivityService.getTaskActivities(taskId)
                .stream()
                .map(activity -> new TaskActivityResponse(
                        activity.getId(),
                        activity.getAction(),
                        activity.getDescription(),
                        activity.getPerformedBy().getId(),
                        activity.getPerformedBy().getFullName(),
                        activity.getCreatedAt()
                ))
                .toList();
    }

    // PERMANENTLY DELETE TASK FROM TRASH
    @Transactional
    public void permanentlyDeleteTask(
            Long organizationId,
            Long projectId,
            Long taskId,
            String email) {

        Project project = getProject(organizationId, projectId);
        User user = getUser(email);

        projectAccessService.checkAdminAccess(project, user);

        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Task not found"));

        if (!task.getProject().getId().equals(projectId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Task not found in this project");
        }

        if (!task.isDeleted()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only deleted tasks can be permanently deleted");
        }

        List<TaskAttachment> attachments =
                attachmentRepository.findByTaskOrderByUploadedAtDesc(task);

        List<String> filePaths = attachments.stream()
                .map(TaskAttachment::getFilePath)
                .filter(path -> path != null && !path.isBlank())
                .toList();

        attachmentRepository.deleteAll(attachments);
        attachmentRepository.flush();

        List<TaskComment> comments =
                commentRepository.findByTaskOrderByCreatedAtAsc(task);

        commentRepository.deleteAll(comments);
        commentRepository.flush();

        List<TaskActivity> activities =
                activityRepository.findByTaskOrderByCreatedAtDesc(task);

        activityRepository.deleteAll(activities);
        activityRepository.flush();

        // DELETE DEPENDENCIES WHERE THIS TASK IS EITHER SIDE
        dependencyRepository.deleteByTaskOrDependsOnTask(task, task);
        dependencyRepository.flush();

        taskRepository.delete(task);
        taskRepository.flush();

        if (!filePaths.isEmpty()) {

            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {

                        @Override
                        public void afterCommit() {

                            for (String filePath : filePaths) {
                                try {
                                    fileStorageService.deleteFile(filePath);
                                } catch (IOException | SecurityException exception) {
                                    logger.error(
                                            "Could not delete attachment file: {}",
                                            filePath,
                                            exception
                                    );
                                }
                            }
                        }
                    }
            );
        }
    }

    // VALIDATE AND GET PROJECT LABELS
    private Set<Label> getTaskLabels(
            List<Long> labelIds,
            Project project) {

        Set<Label> labels = new HashSet<>();

        if (labelIds == null || labelIds.isEmpty()) {
            return labels;
        }

        for (Long labelId : labelIds) {

            if (labelId == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Label ID cannot be null");
            }

            Label label = labelRepository
                    .findByIdAndProject(labelId, project)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Invalid label for this project: " + labelId));

            labels.add(label);
        }

        return labels;
    }

    // GET PROJECT
    private Project getProject(
            Long organizationId,
            Long projectId) {

        Organization organization = organizationRepository
                .findById(organizationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Organization not found"));

        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Project not found"));

        if (!project.getOrganization().getId()
                .equals(organization.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Project not found in this organization");
        }

        return project;
    }

    // GET USER
    private User getUser(String email) {

        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"));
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

    // GET ASSIGNED USER
    private User getAssignedUser(
            Long assignedToId,
            Organization organization) {

        if (assignedToId == null) {
            return null;
        }

        User assignedUser = userRepository.findById(assignedToId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Assigned user not found"));

        checkOrganizationMembership(organization, assignedUser);

        return assignedUser;
    }

    // PARSE TASK STATUS
    private TaskStatus parseStatus(String status) {

        try {
            return TaskStatus.valueOf(
                    status.trim().toUpperCase(Locale.ROOT));

        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid task status");
        }
    }

    // PARSE TASK PRIORITY
    private TaskPriority parsePriority(String priority) {

        try {
            return TaskPriority.valueOf(
                    priority.trim().toUpperCase(Locale.ROOT));

        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid task priority");
        }
    }

    // CONVERT TASK ENTITY TO RESPONSE DTO
    private TaskResponse toResponse(Task task) {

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
                        .<LabelResponse>map(label -> new LabelResponse(
                                label.getId(),
                                label.getName(),
                                label.getColor(),
                                label.getProject().getId(),
                                label.getCreatedAt()
                        ))
                        .toList()
        );
    }
}
