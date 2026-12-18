package com.fsd18.taskassignment.mapper;

import com.fsd18.taskassignment.dto.auth.UserResponseDto;
import com.fsd18.taskassignment.dto.task.AssignmentResponseDto;
import com.fsd18.taskassignment.dto.task.TaskResponseDto;
import com.fsd18.taskassignment.model.Assignment;
import com.fsd18.taskassignment.model.TaskItem;
import com.fsd18.taskassignment.model.User;
import java.util.List;
import java.util.Map;

public final class DtoMapper {

    private DtoMapper() {
    }

    public static UserResponseDto user(User user) {
        return new UserResponseDto(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                user.getCreatedAt());
    }

    public static AssignmentResponseDto assignment(
            Assignment a,
            TaskItem task,
            User member,
            User assignedBy) {
        return new AssignmentResponseDto(
                a.getId(),
                a.getTaskId(),
                task != null ? task.getTitle() : null,
                task != null ? task.getDescription() : null,
                task != null ? task.getStartDate() : null,
                task != null ? task.getDeadline() : null,
                task != null ? task.getStatus() : null,
                a.getMemberId(),
                member != null ? member.getName() : null,
                member != null ? member.getEmail() : null,
                a.getAssignedBy(),
                assignedBy != null ? assignedBy.getName() : null,
                a.getAssignmentDate(),
                a.getProgressStatus(),
                a.getProgressNote(),
                a.getCreatedAt(),
                a.getUpdatedAt());
    }

    public static TaskResponseDto task(
            TaskItem task,
            User creator,
            List<Assignment> taskAssignments,
            Map<String, User> userById) {
        List<AssignmentResponseDto> assignmentDtos = taskAssignments.stream()
                .map(a -> assignment(a, task, userById.get(a.getMemberId()), userById.get(a.getAssignedBy())))
                .toList();

        return new TaskResponseDto(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.getStartDate(),
                task.getDeadline(),
                task.getStatus(),
                task.getCreatedBy(),
                creator != null ? creator.getName() : null,
                creator != null ? creator.getEmail() : null,
                assignmentDtos,
                task.getCreatedAt(),
                task.getUpdatedAt());
    }
}
