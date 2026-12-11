
package com.devflow.devflow_backend.service;

import com.devflow.devflow_backend.dto.AttachmentResponse;
import com.devflow.devflow_backend.entity.*;
import com.devflow.devflow_backend.repository.*;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Paths;
import java.util.List;

@Service
public class TaskAttachmentService {

    private final TaskAttachmentRepository attachmentRepository;
    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final UserRepository userRepository;
    private final FileStorageService fileStorageService;

    public TaskAttachmentService(
            TaskAttachmentRepository attachmentRepository,
            TaskRepository taskRepository,
            ProjectRepository projectRepository,
            OrganizationRepository organizationRepository,
            OrganizationMemberRepository memberRepository,
            UserRepository userRepository,
            FileStorageService fileStorageService) {

        this.attachmentRepository = attachmentRepository;
        this.taskRepository = taskRepository;
        this.projectRepository = projectRepository;
        this.organizationRepository = organizationRepository;
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
        this.fileStorageService = fileStorageService;
    }

    // UPLOAD ATTACHMENT
    @Transactional
    public AttachmentResponse uploadAttachment(
            Long organizationId,
            Long projectId,
            Long taskId,
            MultipartFile file,
            String email) {

        Task task = getAuthorizedTask(
                organizationId, projectId, taskId, email);

        checkTaskNotDeleted(task);

        User user = getUser(email);

        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "File cannot be empty");
        }

        if (file.getSize() > 10 * 1024 * 1024) {
            throw new ResponseStatusException(
                    HttpStatus.PAYLOAD_TOO_LARGE,
                    "File size cannot exceed 10 MB");
        }

        String originalName = file.getOriginalFilename();

        if (originalName == null || originalName.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid file name");
        }

        String safeName = Paths.get(originalName)
                .getFileName()
                .toString();

        String filePath;

        try {
            filePath = fileStorageService.storeFile(file);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, exception.getMessage());
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to store file");
        }

        String storedFileName = Paths.get(filePath)
                .getFileName()
                .toString();

        String contentType = file.getContentType();

        if (contentType == null || contentType.isBlank()) {
            contentType = "application/octet-stream";
        }

        TaskAttachment attachment = new TaskAttachment(
                safeName,
                storedFileName,
                contentType,
                file.getSize(),
                filePath,
                task,
                user
        );

        try {
            TaskAttachment saved =
                    attachmentRepository.save(attachment);

            return toResponse(saved);

        } catch (RuntimeException exception) {

            try {
                fileStorageService.deleteFile(filePath);
            } catch (IOException cleanupException) {
                exception.addSuppressed(cleanupException);
            }

            throw exception;
        }
    }

    // GET ALL ATTACHMENTS
    @Transactional(readOnly = true)
    public List<AttachmentResponse> getAttachments(
            Long organizationId,
            Long projectId,
            Long taskId,
            String email) {

        Task task = getAuthorizedTask(
                organizationId, projectId, taskId, email);

        return attachmentRepository
                .findByTaskOrderByUploadedAtDesc(task)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // GET ATTACHMENT FOR DOWNLOAD
    @Transactional(readOnly = true)
    public TaskAttachment getAttachmentForDownload(
            Long organizationId,
            Long projectId,
            Long taskId,
            Long attachmentId,
            String email) {

        Task task = getAuthorizedTask(
                organizationId, projectId, taskId, email);

        TaskAttachment attachment = attachmentRepository
                .findByIdAndTask(attachmentId, task)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Attachment not found"));

        return attachment;
    }

    // DELETE ATTACHMENT
    @Transactional
    public void deleteAttachment(
            Long organizationId,
            Long projectId,
            Long taskId,
            Long attachmentId,
            String email) {

        Task task = getAuthorizedTask(
                organizationId, projectId, taskId, email);

        checkTaskNotDeleted(task);

        User user = getUser(email);

        TaskAttachment attachment = attachmentRepository
                .findByIdAndTask(attachmentId, task)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Attachment not found"));

        if (!attachment.getUploadedBy().getId().equals(user.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You can only delete your own attachments");
        }

        try {
            fileStorageService.deleteFile(attachment.getFilePath());
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to delete file");
        }

        attachmentRepository.delete(attachment);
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

        var organization = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Organization not found"));

        var project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Project not found"));

        if (!project.getOrganization().getId().equals(organizationId)) {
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
    private AttachmentResponse toResponse(TaskAttachment attachment) {

        return new AttachmentResponse(
                attachment.getId(),
                attachment.getFileName(),
                attachment.getContentType(),
                attachment.getFileSize(),
                attachment.getTask().getId(),
                attachment.getUploadedBy().getId(),
                attachment.getUploadedBy().getFullName(),
                attachment.getUploadedAt()
        );
    }
}
