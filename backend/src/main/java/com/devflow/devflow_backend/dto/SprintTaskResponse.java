
package com.devflow.devflow_backend.dto;

import com.devflow.devflow_backend.enums.TaskPriority;
import com.devflow.devflow_backend.enums.TaskStatus;

import java.time.LocalDate;

public record SprintTaskResponse(
        Long taskId,
        String title,
        String description,
        TaskStatus status,
        TaskPriority priority,
        LocalDate dueDate,
        Long assignedTo,
        String assignedToName,
        Long sprintId
) {}
