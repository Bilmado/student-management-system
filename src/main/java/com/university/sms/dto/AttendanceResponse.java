package com.university.sms.dto;

import com.university.sms.model.Attendance;
import com.university.sms.model.AttendanceStatus;

import java.time.LocalDate;

public record AttendanceResponse(Long id, Long studentId, String studentName, Long courseId, String courseCode,
                                 LocalDate date, AttendanceStatus status, String remarks, String recordedBy) {

    public static AttendanceResponse from(Attendance a) {
        return new AttendanceResponse(a.getId(), a.getStudent().getId(), a.getStudent().getFullName(),
                a.getCourse().getId(), a.getCourse().getCode(), a.getDate(), a.getStatus(), a.getRemarks(),
                a.getRecordedBy());
    }
}
