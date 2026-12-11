
package com.devflow.devflow_backend.service;

import com.devflow.devflow_backend.entity.Task;
import com.devflow.devflow_backend.enums.TaskStatus;
import com.devflow.devflow_backend.repository.TaskRepository;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

@Component
public class TaskReminderScheduler {

    private final TaskRepository taskRepository;
    private final NotificationService notificationService;

    public TaskReminderScheduler(
            TaskRepository taskRepository,
            NotificationService notificationService) {

        this.taskRepository = taskRepository;
        this.notificationService = notificationService;
    }

    // Runs every day at 9:00 AM Indian time
    @Scheduled(
            cron = "0 0 9 * * *",
            zone = "Asia/Kolkata"
    )
    public void sendDueDateReminders() {

        LocalDate tomorrow = LocalDate.now().plusDays(1);

        List<Task> tasks =
                taskRepository
                        .findByDueDateAndAssignedToIsNotNullAndStatusNotAndDeletedFalse(
                                tomorrow,
                                TaskStatus.DONE
                        );

        for (Task task : tasks) {

            // Prevent duplicate reminders
            if (task.isDueDateReminderSent()) {
                continue;
            }

            String message =
                    "Reminder: Your task \""
                            + task.getTitle()
                            + "\" is due tomorrow ("
                            + task.getDueDate()
                            + ").";

            notificationService.createNotification(
                    task.getAssignedTo(),
                    message,
                    "TASK_DUE_SOON"
            );

            task.setDueDateReminderSent(true);

            taskRepository.save(task);
        }
    }
}
