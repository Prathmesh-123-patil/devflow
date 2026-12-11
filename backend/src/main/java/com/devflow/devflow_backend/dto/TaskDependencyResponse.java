
package com.devflow.devflow_backend.dto;

import java.time.Instant;

public record TaskDependencyResponse(
        Long dependencyId,
        Long taskId,
        String taskTitle,
        Long dependsOnTaskId,
        String dependsOnTaskTitle,
        String dependsOnTaskStatus,
        Instant createdAt
) {
}
