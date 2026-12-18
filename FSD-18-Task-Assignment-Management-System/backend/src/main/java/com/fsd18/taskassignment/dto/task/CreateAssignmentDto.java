package com.fsd18.taskassignment.dto.task;

import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;

public record CreateAssignmentDto(
        @NotBlank(message = "Task ID is required")
        String taskId,

        @NotBlank(message = "Member ID is required")
        String memberId,

        LocalDate assignmentDate) {
}
