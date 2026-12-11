
package com.devflow.devflow_backend.dto;

import com.devflow.devflow_backend.enums.UserRole;
import java.time.Instant;

public record UserResponse(
        Long id,
        String fullName,
        String email,
        UserRole role,
        Instant createdAt
) {}
