package com.university.sms.dto;

import com.university.sms.model.AttendanceStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

/** Mark a whole class register for one course and date in a single request. */
public record BulkAttendanceRequest(
        @NotNull(message = "courseId is required") Long courseId,
        @NotNull(message = "date is required") @PastOrPresent(message = "Attendance cannot be recorded for a future date") LocalDate date,
        @NotEmpty(message = "records must contain at least one student") List<@Valid Entry> records) {

    public record Entry(
            @NotNull(message = "studentId is required") Long studentId,
            @NotNull(message = "status is required") AttendanceStatus status,
            @Size(max = 255) String remarks) {
    }
}
