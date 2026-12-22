package com.krikbuzz.backend.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record SignupRequest(
            @NotBlank(message = "Email is required")
            @Email(message = "Enter a valid email address")
            String email,

            @NotBlank(message = "Password is required")
            @Size(min = 6, max = 100, message = "Password must be at least 6 characters")
            String password,

            @NotBlank(message = "Name is required")
            @Size(min = 2, max = 60, message = "Name must be between 2 and 60 characters")
            String name
    ) {
    }

    public record LoginRequest(
            @NotBlank(message = "Email is required")
            @Email(message = "Enter a valid email address")
            String email,

            @NotBlank(message = "Password is required")
            String password
    ) {
    }

    public record UserResponse(
            String id,
            String email,
            String name,
            Role role,
            Instant createdAt
    ) {
        public static UserResponse from(UserDocument user) {
            return new UserResponse(
                    user.getId(),
                    user.getEmail(),
                    user.getName(),
                    user.getRole(),
                    user.getCreatedAt()
            );
        }
    }

    public record AuthResponse(
            String token,
            UserResponse user
    ) {
    }

    public record AuthUserPrincipal(
            String id,
            String email,
            String name,
            Role role
    ) {
    }
}
