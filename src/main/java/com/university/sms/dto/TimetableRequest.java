package com.university.sms.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record TimetableRequest(
        @NotNull(message = "classId is required") Long classId,
        @NotNull(message = "courseId is required") Long courseId,
        Long teacherId,
        @NotNull(message = "dayOfWeek is required (MONDAY ... SUNDAY)") DayOfWeek dayOfWeek,
        @NotNull(message = "startTime is required (HH:mm)") LocalTime startTime,
        @NotNull(message = "endTime is required (HH:mm)") LocalTime endTime,
        @Size(max = 30) String room) {
}
