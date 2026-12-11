
package com.devflow.devflow_backend.dto;

import com.devflow.devflow_backend.enums.TaskStatus;
import com.devflow.devflow_backend.enums.TaskPriority;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record TaskResponse(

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
        List<LabelResponse> labels

) {}
