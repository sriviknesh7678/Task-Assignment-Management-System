package com.fsd18.taskassignment.dto.auth;

public record AuthResponseDto(
        String token,
        String tokenType,
        long expiresInMs,
        UserResponseDto user) {
}
