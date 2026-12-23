package com.university.sms.dto;

import jakarta.validation.constraints.*;

/** Admin edits a login account. password is optional: when given, it replaces the old one. */
public record UserUpdateRequest(
        @NotBlank(message = "Full name is required") @Size(max = 100) String fullName,
        @Email(message = "Email must be a valid email address") @Size(max = 120) String email,
        @Size(min = 6, max = 100, message = "Password must be at least 6 characters") String password) {
}
