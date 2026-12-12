package com.devflow.devflow_backend.service;

import com.devflow.devflow_backend.dto.InviteMemberRequest;
import com.devflow.devflow_backend.dto.OrganizationInvitationResponse;
import com.devflow.devflow_backend.entity.Organization;
import com.devflow.devflow_backend.entity.OrganizationInvitation;
import com.devflow.devflow_backend.entity.OrganizationMember;
import com.devflow.devflow_backend.entity.User;
import com.devflow.devflow_backend.enums.InvitationStatus;
import com.devflow.devflow_backend.enums.MemberRole;
import com.devflow.devflow_backend.repository.OrganizationInvitationRepository;
import com.devflow.devflow_backend.repository.OrganizationMemberRepository;
import com.devflow.devflow_backend.repository.OrganizationRepository;
import com.devflow.devflow_backend.repository.UserRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Locale;
import java.util.List;

@Service
public class OrganizationInvitationService {

    private final OrganizationInvitationRepository invitationRepository;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;

    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${app.frontend-url:http://localhost:5173}")
    private String frontendUrl;

    public OrganizationInvitationService(
            OrganizationInvitationRepository invitationRepository,
            OrganizationRepository organizationRepository,
            OrganizationMemberRepository memberRepository,
            UserRepository userRepository,
            EmailService emailService) {

        this.invitationRepository = invitationRepository;
        this.organizationRepository = organizationRepository;
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
        this.emailService = emailService;
    }

    @Transactional
    public OrganizationInvitationResponse createInvitation(
            Long organizationId,
            InviteMemberRequest request,
            String requesterEmail) {

        Organization organization = organizationRepository
                .findById(organizationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Organization not found"));

        User requester = userRepository.findByEmail(
                        requesterEmail.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));

        boolean isOwner = organization.getCreatedBy().getId()
                .equals(requester.getId());

        OrganizationMember requesterMembership = memberRepository
                .findByOrganizationAndUser(organization, requester)
                .orElse(null);

        boolean isAdmin = requesterMembership != null
                && requesterMembership.getRole() == MemberRole.ADMIN;

        if (!isOwner && !isAdmin) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only OWNER or ADMIN can invite members");
        }

        String invitedEmail = request.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (invitedEmail.equalsIgnoreCase(requester.getEmail())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "You cannot invite yourself");
        }

        MemberRole role;

        try {
            role = MemberRole.valueOf(
                    request.role().trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid member role");
        }

        if (role == MemberRole.OWNER) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "OWNER role is reserved for the organization creator");
        }

        if (isAdmin && role == MemberRole.ADMIN) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only the OWNER can invite ADMIN members");
        }

        User invitedUser = userRepository.findByEmail(invitedEmail)
                .orElse(null);

        if (invitedUser != null
                && memberRepository.existsByOrganizationAndUser(
                        organization, invitedUser)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This user is already a member");
        }

        var existingInvitation = invitationRepository
                .findByOrganizationAndInvitedEmailAndStatus(
                        organization,
                        invitedEmail,
                        InvitationStatus.PENDING
                );

        if (existingInvitation.isPresent()) {
            OrganizationInvitation previous = existingInvitation.get();

            if (previous.getExpiresAt().isAfter(Instant.now())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "A pending invitation already exists for this email");
            }

            previous.expire();
            invitationRepository.save(previous);
        }

        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);

        String rawToken = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);

        OrganizationInvitation invitation = new OrganizationInvitation(
                organization,
                invitedEmail,
                role,
                hashToken(rawToken),
                requester,
                Instant.now().plusSeconds(7 * 24 * 60 * 60)
        );

        OrganizationInvitation saved =
                invitationRepository.save(invitation);

        String invitationLink = frontendUrl.replaceAll("/+$", "")
                + "/#/accept-invitation?token="
                + rawToken;

        emailService.sendOrganizationInvitationEmail(
                invitedEmail,
                organization.getName(),
                requester.getFullName(),
                role.name(),
                invitationLink
        );

        return toResponse(saved);
    }

    @Transactional
    public OrganizationInvitationResponse acceptInvitation(
            String rawToken,
            String authenticatedEmail) {

        if (rawToken == null || rawToken.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invitation token is required");
        }

        OrganizationInvitation invitation = invitationRepository
                .findByTokenHash(hashToken(rawToken))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid invitation token"));

        if (invitation.getStatus() != InvitationStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This invitation is no longer pending");
        }

        if (!invitation.getExpiresAt().isAfter(Instant.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This invitation has expired");
        }

        String normalizedEmail = authenticatedEmail
                .trim()
                .toLowerCase(Locale.ROOT);

        if (!invitation.getInvitedEmail().equalsIgnoreCase(normalizedEmail)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "This invitation belongs to a different email address");
        }

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User account not found"));

        Organization organization = invitation.getOrganization();

        if (memberRepository.existsByOrganizationAndUser(
                organization, user)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "You are already a member of this organization");
        }

        OrganizationMember member = new OrganizationMember(
                organization,
                user,
                invitation.getRole()
        );

        memberRepository.save(member);

        invitation.accept();
        invitationRepository.save(invitation);

        return toResponse(invitation);
    }

    @Transactional(readOnly = true)
    public List<OrganizationInvitationResponse> getPendingInvitations(
            Long organizationId,
            String requesterEmail) {

        Organization organization = organizationRepository
                .findById(organizationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Organization not found"));

        User requester = userRepository.findByEmail(
                        requesterEmail.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));

        boolean isOwner = organization.getCreatedBy().getId()
                .equals(requester.getId());

        OrganizationMember membership = memberRepository
                .findByOrganizationAndUser(organization, requester)
                .orElse(null);

        boolean isAdmin = membership != null
                && membership.getRole() == MemberRole.ADMIN;

        if (!isOwner && !isAdmin) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only OWNER or ADMIN can view pending invitations");
        }

        return invitationRepository
                .findByOrganizationAndStatusOrderByCreatedAtDesc(
                        organization, InvitationStatus.PENDING)
                .stream()
                .filter(invitation ->
                        invitation.getExpiresAt().isAfter(Instant.now()))
                .map(this::toResponse)
                .toList();
    }
    private String hashToken(String token) {

        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    token.getBytes(StandardCharsets.UTF_8));

            return Base64.getEncoder().encodeToString(hash);

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Could not hash invitation token",
                    exception
            );
        }
    }

    private OrganizationInvitationResponse toResponse(
            OrganizationInvitation invitation) {

        return new OrganizationInvitationResponse(
                invitation.getId(),
                invitation.getOrganization().getId(),
                invitation.getOrganization().getName(),
                invitation.getInvitedEmail(),
                invitation.getRole(),
                invitation.getStatus(),
                invitation.getInvitedBy().getFullName(),
                invitation.getExpiresAt(),
                invitation.getCreatedAt()
        );
    }
}
