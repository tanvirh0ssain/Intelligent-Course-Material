package com.courseqa.dto;

import jakarta.validation.constraints.NotBlank;

import java.time.Instant;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank(message = "Username is required") String username,
            @NotBlank(message = "Password is required") String password
    ) {
    }

    public record LoginResponse(
            String token,
            Instant expiresAt,
            UserDtos.UserResponse user
    ) {
    }
}
