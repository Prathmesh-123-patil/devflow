package com.devflow.devflow_backend.controller;

import com.devflow.devflow_backend.dto.AcceptInvitationRequest;
import com.devflow.devflow_backend.dto.InviteMemberRequest;
import com.devflow.devflow_backend.dto.OrganizationInvitationResponse;
import com.devflow.devflow_backend.service.OrganizationInvitationService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class OrganizationInvitationController {

    private final OrganizationInvitationService invitationService;

    public OrganizationInvitationController(
            OrganizationInvitationService invitationService) {
        this.invitationService = invitationService;
    }

    @PostMapping("/organizations/{organizationId}/invitations")
    public ResponseEntity<OrganizationInvitationResponse> createInvitation(
            @PathVariable Long organizationId,
            @Valid @RequestBody InviteMemberRequest request,
            @AuthenticationPrincipal String email) {

        OrganizationInvitationResponse response =
                invitationService.createInvitation(
                        organizationId,
                        request,
                        email
                );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/organizations/{organizationId}/invitations")
    public ResponseEntity<java.util.List<OrganizationInvitationResponse>>
            getPendingInvitations(
                    @PathVariable Long organizationId,
                    @AuthenticationPrincipal String email) {

        return ResponseEntity.ok(
                invitationService.getPendingInvitations(
                        organizationId, email));
    }
    @PostMapping("/invitations/accept")
    public ResponseEntity<OrganizationInvitationResponse> acceptInvitation(
            @Valid @RequestBody AcceptInvitationRequest request,
            @AuthenticationPrincipal String email) {

        OrganizationInvitationResponse response =
                invitationService.acceptInvitation(
                        request.token(),
                        email
                );

        return ResponseEntity.ok(response);
    }
}
