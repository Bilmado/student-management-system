package com.university.sms.dto;

import com.university.sms.model.Role;
import jakarta.validation.constraints.*;

public record RegisterRequest(
        @NotBlank(message = "Username is required")
        @Size(min = 3, max = 50, message = "Username must be 3-50 characters")
        @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "Username may contain only letters, digits, dot, dash and underscore")
        String username,
        @NotBlank(message = "Password is required")
        @Size(min = 6, max = 100, message = "Password must be at least 6 characters")
        String password,
        @NotBlank(message = "Full name is required") @Size(max = 100) String fullName,
        @Email(message = "Email must be a valid email address") String email,
        @NotNull(message = "Role is required (ADMIN, TEACHER, STUDENT or PARENT)") Role role) {
}
