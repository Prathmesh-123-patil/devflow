package com.devflow.devflow_backend.dto;

import com.devflow.devflow_backend.enums.InvitationStatus;
import com.devflow.devflow_backend.enums.MemberRole;

import java.time.Instant;

public record OrganizationInvitationResponse(
        Long id,
        Long organizationId,
        String organizationName,
        String invitedEmail,
        MemberRole role,
        InvitationStatus status,
        String invitedByName,
        Instant expiresAt,
        Instant createdAt
) {}
