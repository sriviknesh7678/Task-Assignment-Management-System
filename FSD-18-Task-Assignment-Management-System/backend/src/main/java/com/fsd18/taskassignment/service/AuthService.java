package com.fsd18.taskassignment.service;

import com.fsd18.taskassignment.dto.auth.AuthResponseDto;
import com.fsd18.taskassignment.dto.auth.LoginRequestDto;
import com.fsd18.taskassignment.dto.auth.RegisterRequestDto;
import com.fsd18.taskassignment.dto.auth.UserResponseDto;
import com.fsd18.taskassignment.exception.ConflictException;
import com.fsd18.taskassignment.mapper.DtoMapper;
import com.fsd18.taskassignment.model.User;
import com.fsd18.taskassignment.model.enums.Role;
import com.fsd18.taskassignment.repository.UserRepository;
import com.fsd18.taskassignment.security.JwtService;
import com.fsd18.taskassignment.security.UserPrincipal;
import java.time.Instant;
import java.util.List;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(UserRepository users,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       JwtService jwtService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    public UserResponseDto register(RegisterRequestDto dto) {
        String normalizedEmail = dto.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("Email is already registered");
        }
        Instant now = Instant.now();
        Role assignedRole = dto.role() != null ? dto.role() : Role.MEMBER;

        User user = User.builder()
                .name(dto.name().trim())
                .email(normalizedEmail)
                .passwordHash(passwordEncoder.encode(dto.password()))
                .role(assignedRole)
                .createdAt(now)
                .updatedAt(now)
                .build();

        return DtoMapper.user(users.save(user));
    }

    public AuthResponseDto login(LoginRequestDto dto) {
        String normalizedEmail = dto.email().trim().toLowerCase();
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, dto.password()));

        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        User user = principal.getUser();
        user.setLastLoginAt(Instant.now());
        users.save(user);

        String token = jwtService.generateToken(principal);
        return new AuthResponseDto(token, "Bearer", jwtService.getExpirationMs(), DtoMapper.user(user));
    }

    public List<UserResponseDto> listMembers() {
        return users.findByRoleOrderByNameAsc(Role.MEMBER).stream()
                .map(DtoMapper::user)
                .toList();
    }
}
