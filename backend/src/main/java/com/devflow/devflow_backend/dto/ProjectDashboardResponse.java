
package com.devflow.devflow_backend.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record ProjectDashboardResponse(

        Long projectId,
        String projectName,

        long totalTasks,
        long todoTasks,
        long inProgressTasks,
        long inReviewTasks,
        long completedTasks,
        long blockedTasks,
        long overdueTasks,

        double completionPercentage,

        Map<String, Long> statusDistribution,

        List<SprintProgressResponse> sprints

) {

    public record SprintProgressResponse(
            Long sprintId,
            String sprintName,
            String status,
            LocalDate startDate,
            LocalDate endDate,
            long totalTasks,
            long completedTasks,
            double progressPercentage
    ) {
    }
}
