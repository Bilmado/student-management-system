package com.university.sms.dto;

import jakarta.validation.constraints.*;

public record SchoolClassRequest(
        @NotBlank(message = "Class name is required") @Size(max = 60) String name,
        @NotNull(message = "Grade level is required")
        @Min(value = 1, message = "Grade level must be at least 1")
        @Max(value = 12, message = "Grade level cannot exceed 12") Integer gradeLevel,
        @NotBlank(message = "Academic year is required")
        @Pattern(regexp = "^\\d{4}/\\d{4}$", message = "Academic year must look like 2026/2027") String academicYear,
        @Size(max = 30) String room,
        @Min(value = 1, message = "Capacity must be at least 1") Integer capacity,
        Long classTeacherId) {
}
