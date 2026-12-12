package com.devflow.devflow_backend.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromEmail;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendPasswordResetEmail(String toEmail, String resetLink) {
        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(fromEmail);
        message.setTo(toEmail);
        message.setSubject("DevFlow - Password Reset");

        message.setText(
                "Hello,\n\n" +
                "We received a request to reset your DevFlow password.\n\n" +
                "Click the link below to reset your password:\n" +
                resetLink + "\n\n" +
                "This link expires in 15 minutes.\n\n" +
                "If you did not request this, please ignore this email.\n\n" +
                "Regards,\nDevFlow Team"
        );

        mailSender.send(message);
    }

    public void sendOrganizationInvitationEmail(
            String toEmail,
            String organizationName,
            String inviterName,
            String role,
            String invitationLink
    ) {
        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(fromEmail);
        message.setTo(toEmail);
        message.setSubject("DevFlow - Team Invitation");

        message.setText(
                "Hello,\n\n" +
                inviterName + " has invited you to join the organization '" +
                organizationName + "' on DevFlow.\n\n" +
                "Your assigned role: " + role + "\n\n" +
                "Accept your invitation using this link:\n" +
                invitationLink + "\n\n" +
                "This invitation expires in 7 days.\n\n" +
                "If you were not expecting this invitation, you can ignore this email.\n\n" +
                "Regards,\nDevFlow Team"
        );

        mailSender.send(message);
    }
}
