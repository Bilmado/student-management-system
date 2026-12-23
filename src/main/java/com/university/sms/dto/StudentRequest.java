package com.university.sms.dto;

import com.university.sms.model.Gender;
import com.university.sms.model.StudentStatus;
import jakarta.validation.constraints.*;

import java.time.LocalDate;

/**
 * Create / update a student. username + password are optional: when given, a STUDENT login
 * account is created for the student.
 */
public record StudentRequest(
        @NotBlank(message = "Student number is required") @Size(max = 20) String studentNumber,
        @NotBlank(message = "First name is required") @Size(max = 50) String firstName,
        @NotBlank(message = "Last name is required") @Size(max = 50) String lastName,
        @NotBlank(message = "Email is required") @Email(message = "Email must be a valid email address") String email,
        @Pattern(regexp = "^[+0-9 ()-]{0,30}$", message = "Phone may contain only digits, spaces, +, -, ( and )") String phone,
        Gender gender,
        @Past(message = "Date of birth must be in the past") LocalDate dateOfBirth,
        @Size(max = 255) String address,
        LocalDate enrollmentDate,
        StudentStatus status,
        Long classId,
        Long parentUserId,
        @Size(min = 3, max = 50, message = "Username must be 3-50 characters") String username,
        @Size(min = 6, max = 100, message = "Password must be at least 6 characters") String password) {
}
