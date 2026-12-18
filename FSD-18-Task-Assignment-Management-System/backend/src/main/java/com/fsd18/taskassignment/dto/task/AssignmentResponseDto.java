package com.fsd18.taskassignment.dto.task;

import com.fsd18.taskassignment.model.enums.ProgressStatus;
import com.fsd18.taskassignment.model.enums.TaskStatus;
import java.time.Instant;
import java.time.LocalDate;

public record AssignmentResponseDto(
        String id,
        String taskId,
        String taskTitle,
        String taskDescription,
        LocalDate startDate,
        LocalDate deadline,
        TaskStatus taskStatus,
        String memberId,
        String memberName,
        String memberEmail,
        String assignedById,
        String assignedByName,
        LocalDate assignmentDate,
        ProgressStatus progressStatus,
        String progressNote,
        Instant createdAt,
        Instant updatedAt) {
}
