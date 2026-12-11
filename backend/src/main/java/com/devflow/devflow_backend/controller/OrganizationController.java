
package com.devflow.devflow_backend.controller;

import com.devflow.devflow_backend.dto.OrganizationRequest;
import com.devflow.devflow_backend.dto.OrganizationResponse;
import com.devflow.devflow_backend.service.OrganizationService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/organizations")
public class OrganizationController {

    private final OrganizationService organizationService;

    public OrganizationController(
            OrganizationService organizationService) {

        this.organizationService = organizationService;
    }

    // Create organization
    @PostMapping
    public ResponseEntity<OrganizationResponse> createOrganization(
            @Valid @RequestBody OrganizationRequest request,
            @AuthenticationPrincipal String email) {

        OrganizationResponse response =
                organizationService.createOrganization(request, email);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Get organizations created by logged-in user
    @GetMapping
    public ResponseEntity<List<OrganizationResponse>> getMyOrganizations(
            @AuthenticationPrincipal String email) {

        List<OrganizationResponse> organizations =
                organizationService.getMyOrganizations(email);

        return ResponseEntity.ok(organizations);
    }
}
