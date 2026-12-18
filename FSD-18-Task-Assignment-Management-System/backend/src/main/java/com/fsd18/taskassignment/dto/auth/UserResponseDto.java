package com.fsd18.taskassignment.dto.auth;

import com.fsd18.taskassignment.model.enums.Role;
import java.time.Instant;

public record UserResponseDto(
        String id,
        String name,
        String email,
        Role role,
        Instant createdAt) {
}
