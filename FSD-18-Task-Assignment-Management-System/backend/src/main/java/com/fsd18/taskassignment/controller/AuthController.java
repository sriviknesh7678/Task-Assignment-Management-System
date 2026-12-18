package com.fsd18.taskassignment.controller;

import com.fsd18.taskassignment.dto.auth.AuthResponseDto;
import com.fsd18.taskassignment.dto.auth.LoginRequestDto;
import com.fsd18.taskassignment.dto.auth.RegisterRequestDto;
import com.fsd18.taskassignment.dto.auth.UserResponseDto;
import com.fsd18.taskassignment.dto.common.ApiResponse;
import com.fsd18.taskassignment.mapper.DtoMapper;
import com.fsd18.taskassignment.security.UserPrincipal;
import com.fsd18.taskassignment.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<UserResponseDto>> register(@Valid @RequestBody RegisterRequestDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("User registered successfully", authService.register(dto)));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponseDto>> login(@Valid @RequestBody LoginRequestDto dto) {
        return ResponseEntity.ok(ApiResponse.ok("Login successful", authService.login(dto)));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserResponseDto>> me(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok("Current user fetched", DtoMapper.user(principal.getUser())));
    }
}
