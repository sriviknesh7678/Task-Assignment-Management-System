package com.fsd18.taskassignment.dto.task;

import com.fsd18.taskassignment.model.enums.TaskStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record TaskResponseDto(
        String id,
        String title,
        String description,
        LocalDate startDate,
        LocalDate deadline,
        TaskStatus status,
        String createdById,
        String createdByName,
        String createdByEmail,
        List<AssignmentResponseDto> assignments,
        Instant createdAt,
        Instant updatedAt) {
}
