
package com.devflow.devflow_backend.controller;

import com.devflow.devflow_backend.dto.AttachmentResponse;
import com.devflow.devflow_backend.entity.TaskAttachment;
import com.devflow.devflow_backend.service.TaskAttachmentService;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

@RestController
@RequestMapping(
        "/api/organizations/{organizationId}/projects/{projectId}/tasks/{taskId}/attachments"
)
public class TaskAttachmentController {

    private final TaskAttachmentService attachmentService;

    public TaskAttachmentController(
            TaskAttachmentService attachmentService) {
        this.attachmentService = attachmentService;
    }

    // UPLOAD ATTACHMENT
    @PostMapping(consumes = "multipart/form-data")
    public ResponseEntity<AttachmentResponse> uploadAttachment(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal String email) {

        AttachmentResponse response =
                attachmentService.uploadAttachment(
                        organizationId, projectId, taskId, file, email);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // GET ALL ATTACHMENTS
    @GetMapping
    public ResponseEntity<List<AttachmentResponse>> getAttachments(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @AuthenticationPrincipal String email) {

        return ResponseEntity.ok(
                attachmentService.getAttachments(
                        organizationId, projectId, taskId, email));
    }

    // DOWNLOAD ATTACHMENT
    @GetMapping("/{attachmentId}/download")
    public ResponseEntity<byte[]> downloadAttachment(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @PathVariable Long attachmentId,
            @AuthenticationPrincipal String email) {

        TaskAttachment attachment =
                attachmentService.getAttachmentForDownload(
                        organizationId,
                        projectId,
                        taskId,
                        attachmentId,
                        email
                );

        try {
            Path filePath = Paths.get(attachment.getFilePath());

            if (!Files.exists(filePath) || !Files.isRegularFile(filePath)) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Attachment file not found");
            }

            byte[] fileBytes = Files.readAllBytes(filePath);

            String contentType = attachment.getContentType();

            MediaType mediaType;

            try {
                mediaType = MediaType.parseMediaType(contentType);
            } catch (Exception exception) {
                mediaType = MediaType.APPLICATION_OCTET_STREAM;
            }

            ContentDisposition disposition = ContentDisposition.attachment()
                    .filename(attachment.getFileName())
                    .build();

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(mediaType);
            headers.setContentLength(fileBytes.length);
            headers.setContentDisposition(disposition);

            return new ResponseEntity<>(
                    fileBytes, headers, HttpStatus.OK);

        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to download attachment");
        }
    }

    // DELETE ATTACHMENT
    @DeleteMapping("/{attachmentId}")
    public ResponseEntity<Void> deleteAttachment(
            @PathVariable Long organizationId,
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @PathVariable Long attachmentId,
            @AuthenticationPrincipal String email) {

        attachmentService.deleteAttachment(
                organizationId, projectId, taskId, attachmentId, email);

        return ResponseEntity.noContent().build();
    }
}
