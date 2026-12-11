
package com.devflow.devflow_backend.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public record TaskRequest(

        @NotBlank(message = "Task title is required")
        @Size(max = 150, message = "Task title cannot exceed 150 characters")
        String title,

        @Size(max = 2000, message = "Description cannot exceed 2000 characters")
        String description,

        @NotBlank(message = "Task status is required")
        String status,

        @NotBlank(message = "Task priority is required")
        String priority,

        @FutureOrPresent(message = "Due date cannot be in the past")
        LocalDate dueDate,

        Long assignedTo,

        List<Long> labelIds

) {}
