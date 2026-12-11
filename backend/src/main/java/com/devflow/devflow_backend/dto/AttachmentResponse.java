
package com.devflow.devflow_backend.dto;

import java.time.Instant;

public record AttachmentResponse(
        Long id,
        String fileName,
        String contentType,
        Long fileSize,
        Long taskId,
        Long uploadedBy,
        String uploadedByName,
        Instant uploadedAt
) {}
