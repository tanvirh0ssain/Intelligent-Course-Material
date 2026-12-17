package com.courseqa.dto;

import com.courseqa.domain.UserRole;
import com.courseqa.domain.UserStatus;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public final class UserDtos {

    private UserDtos() {
    }

    public record UserResponse(
            Long id,
            String username,
            String fullName,
            String email,
            String role,
            String status,
            LocalDateTime createdAt
    ) {
    }

    public record RoleUpdateRequest(@NotNull UserRole role) {
    }

    public record StatusUpdateRequest(@NotNull UserStatus status) {
    }
}
