package com.university.sms.dto;

import com.university.sms.model.TimetableEntry;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record TimetableResponse(Long id, Long classId, String className, Long courseId, String courseCode,
                                String courseTitle, Long teacherId, String teacherName, DayOfWeek dayOfWeek,
                                LocalTime startTime, LocalTime endTime, String room) {

    public static TimetableResponse from(TimetableEntry t) {
        return new TimetableResponse(t.getId(), t.getSchoolClass().getId(), t.getSchoolClass().getName(),
                t.getCourse().getId(), t.getCourse().getCode(), t.getCourse().getTitle(),
                t.getTeacher() == null ? null : t.getTeacher().getId(),
                t.getTeacher() == null ? null : t.getTeacher().getFullName(),
                t.getDayOfWeek(), t.getStartTime(), t.getEndTime(), t.getRoom());
    }
}
