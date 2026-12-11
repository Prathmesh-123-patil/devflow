
package com.devflow.devflow_backend.service;

import com.devflow.devflow_backend.entity.Task;
import com.devflow.devflow_backend.enums.TaskStatus;
import com.devflow.devflow_backend.repository.TaskRepository;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

@Component
public class TaskOverdueScheduler {

    private final TaskRepository taskRepository;
    private final NotificationService notificationService;

    public TaskOverdueScheduler(
            TaskRepository taskRepository,
            NotificationService notificationService) {

        this.taskRepository = taskRepository;
        this.notificationService = notificationService;
    }

    // Runs every day at 9:05 AM Indian time
    @Scheduled(
            cron = "0 5 9 * * *",
            zone = "Asia/Kolkata"
    )
    public void sendOverdueNotifications() {

        LocalDate today = LocalDate.now();

        List<Task> overdueTasks =
                taskRepository
                        .findByDueDateBeforeAndAssignedToIsNotNullAndStatusNotAndOverdueNotificationSentFalseAndDeletedFalse(
                                today,
                                TaskStatus.DONE
                        );

        for (Task task : overdueTasks) {

            if (task.isOverdueNotificationSent()) {
                continue;
            }

            String message =
                    "Overdue Alert: Your task \""
                            + task.getTitle()
                            + "\" was due on "
                            + task.getDueDate()
                            + ". Please complete it as soon as possible.";

            notificationService.createNotification(
                    task.getAssignedTo(),
                    message,
                    "TASK_OVERDUE"
            );

            task.setOverdueNotificationSent(true);

            taskRepository.save(task);
        }
    }
}
