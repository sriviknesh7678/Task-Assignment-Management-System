package com.fsd18.taskassignment.dto.task;

import com.fsd18.taskassignment.model.enums.ProgressStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateProgressDto(
        @NotNull(message = "Progress status is required")
        ProgressStatus progressStatus,

        @Size(max = 500, message = "Progress note must be at most 500 characters")
        String progressNote) {
}
