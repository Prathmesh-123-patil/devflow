
package com.devflow.devflow_backend.dto;

import java.time.Instant;

public record CommentResponse(
        Long id,
        String content,
        Long taskId,
        Long userId,
        String userName,
        Instant createdAt,
        Instant updatedAt
) {}
