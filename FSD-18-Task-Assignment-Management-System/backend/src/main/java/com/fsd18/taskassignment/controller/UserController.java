package com.fsd18.taskassignment.controller;

import com.fsd18.taskassignment.dto.auth.UserResponseDto;
import com.fsd18.taskassignment.dto.common.ApiResponse;
import com.fsd18.taskassignment.service.AuthService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final AuthService authService;

    public UserController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/members")
    @PreAuthorize("hasRole('MANAGER')")
    public ResponseEntity<ApiResponse<List<UserResponseDto>>> listMembers() {
        return ResponseEntity.ok(ApiResponse.ok("Members fetched", authService.listMembers()));
    }
}
