
package com.devflow.devflow_backend.service;

import com.devflow.devflow_backend.entity.Notification;
import com.devflow.devflow_backend.entity.User;
import com.devflow.devflow_backend.repository.NotificationRepository;
import com.devflow.devflow_backend.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@Service
@Transactional
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final NotificationWebSocketService notificationWebSocketService;

    public NotificationService(
            NotificationRepository notificationRepository,
            UserRepository userRepository,
            NotificationWebSocketService notificationWebSocketService) {

        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.notificationWebSocketService = notificationWebSocketService;
    }

    // Get authenticated user
    private User getCurrentUser() {

        String email = SecurityContextHolder.getContext()
                .getAuthentication().getName();

        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"
                ));
    }

    // Create notification and send real-time WebSocket message
    public Notification createNotification(
            User recipient,
            String message,
            String type) {

        Notification notification = new Notification(
                message,
                type,
                recipient
        );

        Notification savedNotification =
                notificationRepository.save(notification);

        // Prepare a lightweight WebSocket payload
        Map<String, Object> payload = Map.of(
                "id", savedNotification.getId(),
                "message", savedNotification.getMessage(),
                "type", savedNotification.getType(),
                "isRead", savedNotification.isRead(),
                "createdAt", savedNotification.getCreatedAt()
        );

        // Send notification to the recipient
        notificationWebSocketService.sendNotification(
                recipient.getEmail(),
                payload
        );

        return savedNotification;
    }

    // Get all notifications
    @Transactional(readOnly = true)
    public List<Notification> getMyNotifications() {

        User user = getCurrentUser();

        return notificationRepository
                .findByRecipientOrderByCreatedAtDesc(user);
    }

    // Get unread notifications
    @Transactional(readOnly = true)
    public List<Notification> getUnreadNotifications() {

        User user = getCurrentUser();

        return notificationRepository
                .findByRecipientAndIsReadFalseOrderByCreatedAtDesc(user);
    }

    // Count unread notifications
    @Transactional(readOnly = true)
    public long getUnreadCount() {

        User user = getCurrentUser();

        return notificationRepository
                .countByRecipientAndIsReadFalse(user);
    }

    // Mark notification as read
    public Notification markAsRead(Long notificationId) {

        User user = getCurrentUser();

        Notification notification = notificationRepository
                .findByIdAndRecipient(notificationId, user)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Notification not found"
                ));

        notification.markAsRead();

        return notificationRepository.save(notification);
    }

    // Mark notification as unread
    public Notification markAsUnread(Long notificationId) {

        User user = getCurrentUser();

        Notification notification = notificationRepository
                .findByIdAndRecipient(notificationId, user)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Notification not found"
                ));

        notification.markAsUnread();

        return notificationRepository.save(notification);
    }

    // Mark all notifications as read
    public int markAllAsRead() {

        User user = getCurrentUser();

        return notificationRepository.markAllAsRead(user);
    }

    // Delete notification
    public void deleteNotification(Long notificationId) {

        User user = getCurrentUser();

        Notification notification = notificationRepository
                .findByIdAndRecipient(notificationId, user)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Notification not found"
                ));

        notificationRepository.delete(notification);
    }
}
