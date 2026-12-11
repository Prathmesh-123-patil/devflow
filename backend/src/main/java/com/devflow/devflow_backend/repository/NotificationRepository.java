
package com.devflow.devflow_backend.repository;

import com.devflow.devflow_backend.entity.Notification;
import com.devflow.devflow_backend.entity.User;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository
        extends JpaRepository<Notification, Long> {

    // Get all notifications for a user
    List<Notification> findByRecipientOrderByCreatedAtDesc(User recipient);

    // Get unread notifications for a user
    List<Notification> findByRecipientAndIsReadFalseOrderByCreatedAtDesc(
            User recipient
    );

    // Count unread notifications
    long countByRecipientAndIsReadFalse(User recipient);

    // Find a notification belonging to a specific user
    Optional<Notification> findByIdAndRecipient(
            Long id,
            User recipient
    );

    // Mark all unread notifications as read for a user
    @Modifying
    @Query("""
            UPDATE Notification n
            SET n.isRead = true
            WHERE n.recipient = :recipient
            AND n.isRead = false
            """)
    int markAllAsRead(@Param("recipient") User recipient);
}
