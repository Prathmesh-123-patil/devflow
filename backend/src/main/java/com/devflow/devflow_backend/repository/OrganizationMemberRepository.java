
package com.devflow.devflow_backend.repository;

import com.devflow.devflow_backend.entity.Organization;
import com.devflow.devflow_backend.entity.OrganizationMember;
import com.devflow.devflow_backend.entity.User;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OrganizationMemberRepository
        extends JpaRepository<OrganizationMember, Long> {

    // Find all members of an organization
    List<OrganizationMember> findByOrganization(
            Organization organization
    );

    // Find a particular member in an organization
    Optional<OrganizationMember> findByOrganizationAndUser(
            Organization organization,
            User user
    );

    // Check whether a user belongs to an organization
    boolean existsByOrganizationAndUser(
            Organization organization,
            User user
    );

    // Delete a member from an organization
    void deleteByOrganizationAndUser(
            Organization organization,
            User user
    );

    // Find a member using organization ID and user email
    Optional<OrganizationMember> findByOrganizationIdAndUserEmail(
            Long organizationId,
            String email
    );
}
