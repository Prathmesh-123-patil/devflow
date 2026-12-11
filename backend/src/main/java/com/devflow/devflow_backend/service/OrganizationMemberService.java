
package com.devflow.devflow_backend.service;

import com.devflow.devflow_backend.dto.AddMemberRequest;
import com.devflow.devflow_backend.dto.OrganizationMemberResponse;
import com.devflow.devflow_backend.entity.Organization;
import com.devflow.devflow_backend.entity.OrganizationMember;
import com.devflow.devflow_backend.entity.User;
import com.devflow.devflow_backend.enums.MemberRole;
import com.devflow.devflow_backend.repository.OrganizationMemberRepository;
import com.devflow.devflow_backend.repository.OrganizationRepository;
import com.devflow.devflow_backend.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class OrganizationMemberService {

    private final OrganizationMemberRepository memberRepository;
    private final OrganizationRepository organizationRepository;
    private final UserRepository userRepository;

    public OrganizationMemberService(
            OrganizationMemberRepository memberRepository,
            OrganizationRepository organizationRepository,
            UserRepository userRepository) {

        this.memberRepository = memberRepository;
        this.organizationRepository = organizationRepository;
        this.userRepository = userRepository;
    }

    // Add a member to an organization
    @Transactional
    public OrganizationMemberResponse addMember(
            Long organizationId,
            AddMemberRequest request,
            String requesterEmail) {

        Organization organization = organizationRepository
                .findById(organizationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Organization not found"));

        // Only the organization creator can add members for now.
        if (!organization.getCreatedBy().getEmail()
                .equalsIgnoreCase(requesterEmail)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only the organization creator can add members");
        }

        String email = request.email().trim().toLowerCase(Locale.ROOT);

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found. The person must register first."));

        if (memberRepository.existsByOrganizationAndUser(organization, user)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "User is already a member of this organization");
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

        OrganizationMember member =
                new OrganizationMember(organization, user, role);

        OrganizationMember saved = memberRepository.save(member);

        return toResponse(saved);
    }

    // Get all members of an organization, including its creator
    @Transactional(readOnly = true)
    public List<OrganizationMemberResponse> getMembers(
            Long organizationId,
            String requesterEmail) {

        Organization organization = organizationRepository
                .findById(organizationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Organization not found"));

        User requester = userRepository.findByEmail(requesterEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));

        boolean isCreator = organization.getCreatedBy().getId()
                .equals(requester.getId());

        boolean isMember = memberRepository
                .existsByOrganizationAndUser(organization, requester);

        if (!isCreator && !isMember) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not a member of this organization");
        }

        List<OrganizationMemberResponse> members =
                new ArrayList<>(
                        memberRepository.findByOrganization(organization)
                                .stream()
                                .map(this::toResponse)
                                .toList()
                );

        User creator = organization.getCreatedBy();

        boolean creatorAlreadyIncluded = members.stream()
                .anyMatch(member ->
                        member.userId().equals(creator.getId()));

        if (!creatorAlreadyIncluded) {
            members.add(new OrganizationMemberResponse(
                    null,
                    creator.getId(),
                    creator.getFullName(),
                    creator.getEmail(),
                    MemberRole.OWNER,
                    null
            ));
        }

        return members;
    }

    // Convert entity into response DTO
    private OrganizationMemberResponse toResponse(
            OrganizationMember member) {

        return new OrganizationMemberResponse(
                member.getId(),
                member.getUser().getId(),
                member.getUser().getFullName(),
                member.getUser().getEmail(),
                member.getRole(),
                member.getJoinedAt()
        );
    }
}
