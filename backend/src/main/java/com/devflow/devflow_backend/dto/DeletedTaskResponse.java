
package com.devflow.devflow_backend.dto;

import com.devflow.devflow_backend.enums.TaskPriority;
import com.devflow.devflow_backend.enums.TaskStatus;

import java.time.Instant;
import java.time.LocalDate;

public record DeletedTaskResponse(

        Long id,
        String title,
        String description,
        TaskStatus status,
        TaskPriority priority,
        LocalDate dueDate,
        Long projectId,
        Long assignedTo,
        String assignedToName,
        Long createdBy,
        Instant createdAt,
        Instant deletedAt,
        Long deletedBy,
        String deletedByName

) {
}
