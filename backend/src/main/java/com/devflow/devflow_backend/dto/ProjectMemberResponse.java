package com.devflow.devflow_backend.dto;

import com.devflow.devflow_backend.enums.ProjectRole;
import java.time.Instant;

public record ProjectMemberResponse(
        Long memberId,
        Long userId,
        String fullName,
        String email,
        ProjectRole role,
        Instant joinedAt
) {}