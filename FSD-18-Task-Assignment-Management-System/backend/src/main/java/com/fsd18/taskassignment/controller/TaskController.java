package com.fsd18.taskassignment.controller;

import com.fsd18.taskassignment.dto.common.ApiResponse;
import com.fsd18.taskassignment.dto.task.AssignmentResponseDto;
import com.fsd18.taskassignment.dto.task.CreateTaskDto;
import com.fsd18.taskassignment.dto.task.TaskResponseDto;
import com.fsd18.taskassignment.security.UserPrincipal;
import com.fsd18.taskassignment.service.TaskAssignmentService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskAssignmentService service;

    public TaskController(TaskAssignmentService service) {
        this.service = service;
    }

    @PostMapping
    @PreAuthorize("hasRole('MANAGER')")
    public ResponseEntity<ApiResponse<TaskResponseDto>> createTask(
            @Valid @RequestBody CreateTaskDto dto,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Task created successfully", service.createTask(dto, principal)));
    }

    @GetMapping
    @PreAuthorize("hasRole('MANAGER')")
    public ResponseEntity<ApiResponse<List<TaskResponseDto>>> getAllTasks(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok("All tasks fetched", service.getAllTasks(principal)));
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('MEMBER')")
    public ResponseEntity<ApiResponse<List<AssignmentResponseDto>>> getMyTasks(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok("Assigned tasks fetched", service.getMyAssignments(principal)));
    }
}
