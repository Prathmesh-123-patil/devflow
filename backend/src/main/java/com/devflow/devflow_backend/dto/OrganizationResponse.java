
package com.devflow.devflow_backend.dto;

import java.time.Instant;

public record OrganizationResponse(
        Long id,
        String name,
        String description,
        Long createdBy,
        Instant createdAt
) {}
