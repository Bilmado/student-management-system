package com.university.sms.dto;

import com.university.sms.model.AttendanceStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record AttendanceRequest(
        @NotNull(message = "studentId is required") Long studentId,
        @NotNull(message = "courseId is required") Long courseId,
        @NotNull(message = "date is required") @PastOrPresent(message = "Attendance cannot be recorded for a future date") LocalDate date,
        @NotNull(message = "status is required (PRESENT, ABSENT, LATE or EXCUSED)") AttendanceStatus status,
        @Size(max = 255) String remarks) {
}
