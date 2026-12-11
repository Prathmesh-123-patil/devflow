
package com.devflow.devflow_backend.dto;

import com.devflow.devflow_backend.enums.SprintStatus;
import java.time.LocalDate;

public record SprintReportResponse(
        Long sprintId,
        String sprintName,
        String sprintGoal,
        SprintStatus sprintStatus,
        LocalDate startDate,
        LocalDate endDate,

        long totalTasks,
        long completedTasks,
        long pendingTasks,
        long inProgressTasks,
        long blockedTasks,

        long highPriorityTasks,
        long urgentTasks,
        long overdueTasks,

        double progressPercentage
) {}
