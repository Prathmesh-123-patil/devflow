
package com.devflow.devflow_backend.dto;

public record SprintProgressResponse(
        Long sprintId,
        String sprintName,
        long totalTasks,
        long completedTasks,
        long pendingTasks,
        double progressPercentage
) {}
