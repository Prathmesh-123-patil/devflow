
package com.devflow.devflow_backend.controller;

import com.devflow.devflow_backend.dto.AddMemberRequest;
import com.devflow.devflow_backend.dto.OrganizationMemberResponse;
import com.devflow.devflow_backend.service.OrganizationMemberService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/organizations/{organizationId}/members")
public class OrganizationMemberController {

    private final OrganizationMemberService memberService;

    public OrganizationMemberController(
            OrganizationMemberService memberService) {
        this.memberService = memberService;
    }

    // Add a member
    @PostMapping
    public ResponseEntity<OrganizationMemberResponse> addMember(
            @PathVariable Long organizationId,
            @Valid @RequestBody AddMemberRequest request,
            @AuthenticationPrincipal String email) {

        OrganizationMemberResponse response =
                memberService.addMember(
                        organizationId, request, email);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // Get all organization members
    @GetMapping
    public ResponseEntity<List<OrganizationMemberResponse>> getMembers(
            @PathVariable Long organizationId,
            @AuthenticationPrincipal String email) {

        List<OrganizationMemberResponse> members =
                memberService.getMembers(organizationId, email);

        return ResponseEntity.ok(members);
    }
}
