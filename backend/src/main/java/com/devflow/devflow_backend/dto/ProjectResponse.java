
package com.devflow.devflow_backend.dto;

import com.devflow.devflow_backend.enums.ProjectStatus;
import java.time.Instant;
import java.time.LocalDate;

public record ProjectResponse(
        Long id,
        String name,
        String description,
        ProjectStatus status,
        LocalDate startDate,
        LocalDate dueDate,
        Long organizationId,
        Long createdBy,
        Instant createdAt
) {}
