
package com.devflow.devflow_backend.dto;

import com.devflow.devflow_backend.enums.SprintStatus;

import java.time.Instant;
import java.time.LocalDate;

public record SprintResponse(
        Long id,
        String name,
        String goal,
        SprintStatus status,
        LocalDate startDate,
        LocalDate endDate,
        Long projectId,
        Instant createdAt
) {}
