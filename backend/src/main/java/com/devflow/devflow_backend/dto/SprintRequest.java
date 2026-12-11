
package com.devflow.devflow_backend.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record SprintRequest(

        @NotBlank(message = "Sprint name is required")
        @Size(max = 150, message = "Sprint name cannot exceed 150 characters")
        String name,

        @Size(max = 1000, message = "Sprint goal cannot exceed 1000 characters")
        String goal,

        @NotNull(message = "Start date is required")
        @FutureOrPresent(message = "Start date cannot be in the past")
        LocalDate startDate,

        @NotNull(message = "End date is required")
        @FutureOrPresent(message = "End date cannot be in the past")
        LocalDate endDate

) {}
