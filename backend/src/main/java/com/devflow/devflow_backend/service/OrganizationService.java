
package com.devflow.devflow_backend.service;

import com.devflow.devflow_backend.dto.OrganizationRequest;
import com.devflow.devflow_backend.dto.OrganizationResponse;
import com.devflow.devflow_backend.entity.Organization;
import com.devflow.devflow_backend.entity.User;
import com.devflow.devflow_backend.repository.OrganizationRepository;
import com.devflow.devflow_backend.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class OrganizationService {

    private final OrganizationRepository organizationRepository;
    private final UserRepository userRepository;

    public OrganizationService(
            OrganizationRepository organizationRepository,
            UserRepository userRepository) {

        this.organizationRepository = organizationRepository;
        this.userRepository = userRepository;
    }

    // Create a new organization
    @Transactional
    public OrganizationResponse createOrganization(
            OrganizationRequest request, String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));

        Organization organization = new Organization(
                request.name().trim(),
                request.description(),
                user
        );

        Organization saved = organizationRepository.save(organization);

        return new OrganizationResponse(
                saved.getId(),
                saved.getName(),
                saved.getDescription(),
                user.getId(),
                saved.getCreatedAt()
        );
    }

    // Get all organizations created by the logged-in user
    @Transactional(readOnly = true)
    public List<OrganizationResponse> getMyOrganizations(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));

        return organizationRepository.findByCreatedBy(user)
                .stream()
                .map(organization -> new OrganizationResponse(
                        organization.getId(),
                        organization.getName(),
                        organization.getDescription(),
                        organization.getCreatedBy().getId(),
                        organization.getCreatedAt()
                ))
                .toList();
    }
}
