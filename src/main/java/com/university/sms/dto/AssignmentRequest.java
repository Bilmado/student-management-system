package com.university.sms.dto;

import jakarta.validation.constraints.*;

import java.time.LocalDateTime;

public record AssignmentRequest(
        @NotNull(message = "courseId is required") Long courseId,
        @NotBlank(message = "Title is required") @Size(max = 120) String title,
        @Size(max = 2000) String description,
        @NotNull(message = "dueDate is required (yyyy-MM-ddTHH:mm:ss)") LocalDateTime dueDate,
        @NotNull(message = "maxMarks is required") @Min(value = 1, message = "maxMarks must be at least 1") Integer maxMarks) {
}
