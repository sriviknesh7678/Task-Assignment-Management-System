package com.fsd18.taskassignment.controller;

import com.fsd18.taskassignment.dto.common.ApiResponse;
import com.fsd18.taskassignment.dto.task.AssignmentResponseDto;
import com.fsd18.taskassignment.dto.task.CreateAssignmentDto;
import com.fsd18.taskassignment.dto.task.UpdateProgressDto;
import com.fsd18.taskassignment.security.UserPrincipal;
import com.fsd18.taskassignment.service.TaskAssignmentService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/assignments")
public class AssignmentController {

    private final TaskAssignmentService service;

    public AssignmentController(TaskAssignmentService service) {
        this.service = service;
    }

    @PostMapping
    @PreAuthorize("hasRole('MANAGER')")
    public ResponseEntity<ApiResponse<AssignmentResponseDto>> assign(
            @Valid @RequestBody CreateAssignmentDto dto,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Task assigned to member", service.assignTask(dto, principal)));
    }

    @GetMapping
    @PreAuthorize("hasRole('MANAGER')")
    public ResponseEntity<ApiResponse<List<AssignmentResponseDto>>> getAllAssignments(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok("All assignments fetched", service.getAllAssignments(principal)));
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('MEMBER')")
    public ResponseEntity<ApiResponse<List<AssignmentResponseDto>>> getMyAssignments(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok("My assignments fetched", service.getMyAssignments(principal)));
    }

    @PatchMapping("/{id}/progress")
    @PreAuthorize("hasRole('MEMBER')")
    public ResponseEntity<ApiResponse<AssignmentResponseDto>> updateProgress(
            @PathVariable String id,
            @Valid @RequestBody UpdateProgressDto dto,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok("Task progress updated", service.updateProgress(id, dto, principal)));
    }
}
