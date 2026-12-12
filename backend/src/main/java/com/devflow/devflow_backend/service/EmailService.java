package com.devflow.devflow_backend.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Service
public class EmailService {

    private final RestClient brevoClient;
    private final String fromEmail;

    public EmailService(
            @Value("${BREVO_API_KEY}") String apiKey,
            @Value("${MAIL_FROM}") String fromEmail
    ) {
        this.fromEmail = fromEmail;

        this.brevoClient = RestClient.builder()
                .baseUrl("https://api.brevo.com/v3")
                .defaultHeader("api-key", apiKey)
                .defaultHeader("accept", "application/json")
                .build();
    }

    private void sendEmail(String toEmail, String subject, String content) {

        Map<String, Object> sender = Map.of(
                "name", "DevFlow Team",
                "email", fromEmail
        );

        Map<String, Object> recipient = Map.of(
                "email", toEmail
        );

        Map<String, Object> request = Map.of(
                "sender", sender,
                "to", List.of(recipient),
                "subject", subject,
                "textContent", content
        );

        brevoClient.post()
                .uri("/smtp/email")
                .body(request)
                .retrieve()
                .toBodilessEntity();
    }

    public void sendPasswordResetEmail(String toEmail, String resetLink) {

        String content =
                "Hello,\n\n" +
                "We received a request to reset your DevFlow password.\n\n" +
                "Click the link below to reset your password:\n" +
                resetLink + "\n\n" +
                "This link expires in 15 minutes.\n\n" +
                "If you did not request this, please ignore this email.\n\n" +
                "Regards,\nDevFlow Team";

        sendEmail(toEmail, "DevFlow - Password Reset", content);
    }

    public void sendOrganizationInvitationEmail(
            String toEmail,
            String organizationName,
            String inviterName,
            String role,
            String invitationLink
    ) {

        String content =
                "Hello,\n\n" +
                inviterName + " has invited you to join the organization '" +
                organizationName + "' on DevFlow.\n\n" +
                "Your assigned role: " + role + "\n\n" +
                "Accept your invitation using this link:\n" +
                invitationLink + "\n\n" +
                "This invitation expires in 7 days.\n\n" +
                "If you were not expecting this invitation, you can ignore this email.\n\n" +
                "Regards,\nDevFlow Team";

        sendEmail(toEmail, "DevFlow - Team Invitation", content);
    }
}
