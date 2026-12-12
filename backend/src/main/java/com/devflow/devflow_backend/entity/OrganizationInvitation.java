package com.devflow.devflow_backend.entity;

import com.devflow.devflow_backend.enums.InvitationStatus;
import com.devflow.devflow_backend.enums.MemberRole;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(
    name = "organization_invitations",
    indexes = {
        @Index(
            name = "idx_invitation_email_status",
            columnList = "invited_email, status"
        ),
        @Index(
            name = "idx_invitation_organization",
            columnList = "organization_id"
        )
    }
)
public class OrganizationInvitation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;

    @Column(name = "invited_email", nullable = false, length = 255)
    private String invitedEmail;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MemberRole role;

    @Column(name = "token_hash", nullable = false, unique = true, length = 255)
    private String tokenHash;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "invited_by", nullable = false)
    private User invitedBy;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InvitationStatus status = InvitationStatus.PENDING;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected OrganizationInvitation() {
    }

    public OrganizationInvitation(
            Organization organization,
            String invitedEmail,
            MemberRole role,
            String tokenHash,
            User invitedBy,
            Instant expiresAt
    ) {
        this.organization = organization;
        this.invitedEmail = invitedEmail;
        this.role = role;
        this.tokenHash = tokenHash;
        this.invitedBy = invitedBy;
        this.expiresAt = expiresAt;
        this.status = InvitationStatus.PENDING;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Organization getOrganization() {
        return organization;
    }

    public String getInvitedEmail() {
        return invitedEmail;
    }

    public MemberRole getRole() {
        return role;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public User getInvitedBy() {
        return invitedBy;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public InvitationStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void accept() {
        this.status = InvitationStatus.ACCEPTED;
    }

    public void reject() {
        this.status = InvitationStatus.REJECTED;
    }

    public void expire() {
        this.status = InvitationStatus.EXPIRED;
    }
}
