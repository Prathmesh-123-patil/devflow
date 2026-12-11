
package com.devflow.devflow_backend.dto;

import java.time.Instant;

public record TaskActivityResponse(
        Long id,
        String action,
        String description,
        Long performedById,
        String performedByName,
        Instant createdAt
) {
}
