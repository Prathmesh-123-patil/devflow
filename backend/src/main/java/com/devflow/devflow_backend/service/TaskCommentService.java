
package com.devflow.devflow_backend.service;

import com.devflow.devflow_backend.dto.CommentRequest;
import com.devflow.devflow_backend.dto.CommentResponse;
import com.devflow.devflow_backend.entity.Task;
import com.devflow.devflow_backend.entity.TaskComment;
import com.devflow.devflow_backend.entity.User;
import com.devflow.devflow_backend.repository.OrganizationMemberRepository;
import com.devflow.devflow_backend.repository.OrganizationRepository;
import com.devflow.devflow_backend.repository.ProjectRepository;
import com.devflow.devflow_backend.repository.TaskCommentRepository;
import com.devflow.devflow_backend.repository.TaskRepository;
import com.devflow.devflow_backend.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;

@Service
public class TaskCommentService {

    private final TaskCommentRepository commentRepository;
    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public TaskCommentService(
            TaskCommentRepository commentRepository,
            TaskRepository taskRepository,
            ProjectRepository projectRepository,
            OrganizationRepository organizationRepository,
            OrganizationMemberRepository memberRepository,
            UserRepository userRepository,
            NotificationService notificationService) {

        this.commentRepository = commentRepository;
        this.taskRepository = taskRepository;
        this.projectRepository = projectRepository;
        this.organizationRepository = organizationRepository;
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    // ADD COMMENT
    @Transactional
    public CommentResponse addComment(
            Long organizationId,
            Long projectId,
            Long taskId,
            CommentRequest request,
            String email) {

        Task task = getAuthorizedTask(
                organizationId, projectId, taskId, email);

        checkTaskNotDeleted(task);

        User user = getUser(email);

        TaskComment comment = new TaskComment(
                request.content().trim(),
                task,
                user
        );

        TaskComment savedComment = commentRepository.save(comment);

        User creator = task.getCreatedBy();

        if (creator != null
                && !Objects.equals(creator.getId(), user.getId())) {

            notificationService.createNotification(
                    creator,
                    user.getFullName() + " commented on your task: "
                            + task.getTitle(),
                    "TASK_COMMENT"
            );
        }

        User assignee = task.getAssignedTo();

        if (assignee != null
                && !Objects.equals(assignee.getId(), user.getId())
                && (creator == null
                || !Objects.equals(assignee.getId(), creator.getId()))) {

            notificationService.createNotification(
                    assignee,
                    user.getFullName() + " commented on your assigned task: "
                            + task.getTitle(),
                    "TASK_COMMENT"
            );
        }

        return toResponse(savedComment);
    }

    // GET ALL COMMENTS
    @Transactional(readOnly = true)
    public List<CommentResponse> getComments(
            Long organizationId,
            Long projectId,
            Long taskId,
            String email) {

        Task task = getAuthorizedTask(
                organizationId, projectId, taskId, email);

        return commentRepository
                .findByTaskOrderByCreatedAtAsc(task)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // UPDATE COMMENT
    @Transactional
    public CommentResponse updateComment(
            Long organizationId,
            Long projectId,
            Long taskId,
            Long commentId,
            CommentRequest request,
            String email) {

        Task task = getAuthorizedTask(
                organizationId, projectId, taskId, email);

        checkTaskNotDeleted(task);

        User user = getUser(email);

        TaskComment comment = commentRepository
                .findByIdAndTask(commentId, task)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Comment not found"));

        if (!comment.getUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You can only edit your own comments");
        }

        comment.updateContent(request.content().trim());

        return toResponse(commentRepository.save(comment));
    }

    // DELETE COMMENT
    @Transactional
    public void deleteComment(
            Long organizationId,
            Long projectId,
            Long taskId,
            Long commentId,
            String email) {

        Task task = getAuthorizedTask(
                organizationId, projectId, taskId, email);

        checkTaskNotDeleted(task);

        User user = getUser(email);

        TaskComment comment = commentRepository
                .findByIdAndTask(commentId, task)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Comment not found"));

        if (!comment.getUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You can only delete your own comments");
        }

        commentRepository.delete(comment);
    }

    // PREVENT OPERATIONS ON DELETED TASKS
    private void checkTaskNotDeleted(Task task) {
        if (task.isDeleted()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Task not found");
        }
    }

    // VERIFY TASK AND ORGANIZATION ACCESS
    private Task getAuthorizedTask(
            Long organizationId,
            Long projectId,
            Long taskId,
            String email) {

        var organization = organizationRepository
                .findById(organizationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Organization not found"));

        var project = projectRepository
                .findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Project not found"));

        if (!project.getOrganization().getId()
                .equals(organization.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Project not found in this organization");
        }

        User user = getUser(email);

        boolean isCreator = organization.getCreatedBy()
                .getId().equals(user.getId());

        boolean isMember = memberRepository
                .existsByOrganizationAndUser(organization, user);

        if (!isCreator && !isMember) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not a member of this organization");
        }

        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Task not found"));

        if (!task.getProject().getId().equals(projectId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Task not found in this project");
        }

        return task;
    }

    // GET USER
    private User getUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));
    }

    // CONVERT ENTITY TO RESPONSE
    private CommentResponse toResponse(TaskComment comment) {
        return new CommentResponse(
                comment.getId(),
                comment.getContent(),
                comment.getTask().getId(),
                comment.getUser().getId(),
                comment.getUser().getFullName(),
                comment.getCreatedAt(),
                comment.getUpdatedAt()
        );
    }
}
