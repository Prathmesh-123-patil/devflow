
package com.devflow.devflow_backend.dto;

import com.devflow.devflow_backend.enums.MemberRole;
import java.time.Instant;

public record OrganizationMemberResponse(
        Long id,
        Long userId,
        String fullName,
        String email,
        MemberRole role,
        Instant joinedAt
) {}
