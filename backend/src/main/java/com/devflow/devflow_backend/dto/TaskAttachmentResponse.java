
package com.devflow.devflow_backend.dto;

import java.time.Instant;

public class TaskAttachmentResponse {

    private Long id;
    private String fileName;
    private String contentType;
    private Long fileSize;
    private Instant uploadedAt;

    public TaskAttachmentResponse(
            Long id,
            String fileName,
            String contentType,
            Long fileSize,
            Instant uploadedAt
    ) {
        this.id = id;
        this.fileName = fileName;
        this.contentType = contentType;
        this.fileSize = fileSize;
        this.uploadedAt = uploadedAt;
    }

    public Long getId() {
        return id;
    }

    public String getFileName() {
        return fileName;
    }

    public String getContentType() {
        return contentType;
    }

    public Long getFileSize() {
        return fileSize;
    }

    public Instant getUploadedAt() {
        return uploadedAt;
    }
}
