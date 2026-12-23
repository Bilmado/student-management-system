package com.university.sms.dto;

import jakarta.validation.constraints.*;

import java.time.LocalDate;

public record TeacherRequest(
        @NotBlank(message = "Staff number is required") @Size(max = 20) String staffNumber,
        @NotBlank(message = "First name is required") @Size(max = 50) String firstName,
        @NotBlank(message = "Last name is required") @Size(max = 50) String lastName,
        @NotBlank(message = "Email is required") @Email(message = "Email must be a valid email address") String email,
        @Pattern(regexp = "^[+0-9 ()-]{0,30}$", message = "Phone may contain only digits, spaces, +, -, ( and )") String phone,
        @Size(max = 80) String department,
        @PastOrPresent(message = "Hire date cannot be in the future") LocalDate hireDate,
        @Size(min = 3, max = 50, message = "Username must be 3-50 characters") String username,
        @Size(min = 6, max = 100, message = "Password must be at least 6 characters") String password) {
}
