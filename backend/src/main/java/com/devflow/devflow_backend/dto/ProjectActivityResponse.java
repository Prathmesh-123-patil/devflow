
package com.devflow.devflow_backend.dto;

import java.time.Instant;

public record ProjectActivityResponse(
        Long id,
        Long taskId,
        String taskTitle,
        String action,
        String description,
        Long performedById,
        String performedByName,
        Instant createdAt
) {
}
