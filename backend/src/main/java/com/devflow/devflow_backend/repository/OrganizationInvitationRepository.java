package com.devflow.devflow_backend.repository;

import com.devflow.devflow_backend.entity.Organization;
import com.devflow.devflow_backend.entity.OrganizationInvitation;
import com.devflow.devflow_backend.enums.InvitationStatus;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OrganizationInvitationRepository
        extends JpaRepository<OrganizationInvitation, Long> {

    Optional<OrganizationInvitation> findByTokenHash(String tokenHash);

    Optional<OrganizationInvitation>
            findByOrganizationAndInvitedEmailAndStatus(
                    Organization organization,
                    String invitedEmail,
                    InvitationStatus status
            );

    boolean existsByOrganizationAndInvitedEmailAndStatus(
            Organization organization,
            String invitedEmail,
            InvitationStatus status
    );

    List<OrganizationInvitation>
            findByOrganizationAndStatusOrderByCreatedAtDesc(
                    Organization organization,
                    InvitationStatus status
            );
}
