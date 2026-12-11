package com.devflow.devflow_backend.dto;

import java.time.Instant;

public record LabelResponse(
        Long id,
        String name,
        String color,
        Long projectId,
        Instant createdAt
) {}