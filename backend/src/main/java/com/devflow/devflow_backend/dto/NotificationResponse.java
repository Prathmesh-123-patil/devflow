
package com.devflow.devflow_backend.dto;

import java.time.Instant;

public record NotificationResponse(
        Long id,
        String message,
        String type,
        boolean isRead,
        Instant createdAt
) {}
