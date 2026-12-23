package com.university.sms.dto;

import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.time.LocalTime;

public record ExamRequest(
        @NotNull(message = "courseId is required") Long courseId,
        @NotBlank(message = "Title is required") @Size(max = 120) String title,
        @NotNull(message = "examDate is required (yyyy-MM-dd)") LocalDate examDate,
        @NotNull(message = "startTime is required (HH:mm)") LocalTime startTime,
        @NotNull(message = "endTime is required (HH:mm)") LocalTime endTime,
        @Size(max = 30) String room,
        @NotNull(message = "maxMarks is required") @Min(value = 1, message = "maxMarks must be at least 1") Integer maxMarks) {
}
