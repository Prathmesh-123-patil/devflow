
package com.devflow.devflow_backend.controller;

import com.devflow.devflow_backend.dto.NotificationResponse;
import com.devflow.devflow_backend.entity.Notification;
import com.devflow.devflow_backend.service.NotificationService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(
            NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    // Get all notifications
    @GetMapping
    public List<NotificationResponse> getMyNotifications() {
        return notificationService.getMyNotifications()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Get unread notifications
    @GetMapping("/unread")
    public List<NotificationResponse> getUnreadNotifications() {
        return notificationService.getUnreadNotifications()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Get unread notification count
    @GetMapping("/unread/count")
    public long getUnreadCount() {
        return notificationService.getUnreadCount();
    }

    // Mark notification as read
    @PatchMapping("/{notificationId}/read")
    public NotificationResponse markAsRead(
            @PathVariable Long notificationId) {
        return toResponse(
                notificationService.markAsRead(notificationId)
        );
    }

    // Mark notification as unread
    @PatchMapping("/{notificationId}/unread")
    public NotificationResponse markAsUnread(
            @PathVariable Long notificationId) {
        return toResponse(
                notificationService.markAsUnread(notificationId)
        );
    }

    // Mark all notifications as read
    @PatchMapping("/read-all")
    public ResponseEntity<Map<String, Object>> markAllAsRead() {

        int updatedCount = notificationService.markAllAsRead();

        return ResponseEntity.ok(
                Map.of(
                        "message", "All notifications marked as read",
                        "updatedCount", updatedCount
                )
        );
    }

    // Delete notification
    @DeleteMapping("/{notificationId}")
    public ResponseEntity<Void> deleteNotification(
            @PathVariable Long notificationId) {

        notificationService.deleteNotification(notificationId);
        return ResponseEntity.noContent().build();
    }

    // Convert entity into response DTO
    private NotificationResponse toResponse(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getMessage(),
                notification.getType(),
                notification.isRead(),
                notification.getCreatedAt()
        );
    }
}
