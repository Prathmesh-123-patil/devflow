
package com.devflow.devflow_backend.controller;

import com.devflow.devflow_backend.service.PasswordResetService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth/password")
public class PasswordResetController {

    private final PasswordResetService passwordResetService;

    public PasswordResetController(
            PasswordResetService passwordResetService
    ) {
        this.passwordResetService = passwordResetService;
    }

    public record ForgotPasswordRequest(
            @NotBlank
            @Email
            String email
    ) {}

    public record ResetPasswordRequest(
            @NotBlank
            String token,

            @NotBlank
            @Size(min = 8, message = "Password must contain at least 8 characters")
            String newPassword
    ) {}

    @PostMapping("/forgot")
    public ResponseEntity<?> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request
    ) {

        passwordResetService.createResetToken(
                request.email()
        );

        return ResponseEntity.ok(
                Map.of(
                        "message",
                        "If the account exists, a password reset email has been sent."
                )
        );
    }

    @PostMapping("/reset")
    public ResponseEntity<?> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request
    ) {

        passwordResetService.resetPassword(
                request.token(),
                request.newPassword()
        );

        return ResponseEntity.ok(
                Map.of(
                        "message",
                        "Password reset successfully"
                )
        );
    }
}
