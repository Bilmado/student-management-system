package com.university.sms.dto;

import jakarta.validation.constraints.*;

public record CourseRequest(
        @NotBlank(message = "Course code is required") @Size(max = 20) String code,
        @NotBlank(message = "Course title is required") @Size(max = 120) String title,
        @Size(max = 1000) String description,
        @NotNull(message = "Credits are required")
        @Min(value = 1, message = "Credits must be at least 1")
        @Max(value = 10, message = "Credits cannot exceed 10") Integer credits,
        Long teacherId,
        Long classId) {
}
