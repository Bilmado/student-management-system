package com.university.sms.dto;

import com.university.sms.model.Course;

public record CourseResponse(Long id, String code, String title, String description, Integer credits, Long teacherId,
                             String teacherName, Long classId, String className) {

    public static CourseResponse from(Course c) {
        return new CourseResponse(c.getId(), c.getCode(), c.getTitle(), c.getDescription(), c.getCredits(),
                c.getTeacher() == null ? null : c.getTeacher().getId(),
                c.getTeacher() == null ? null : c.getTeacher().getFullName(),
                c.getSchoolClass() == null ? null : c.getSchoolClass().getId(),
                c.getSchoolClass() == null ? null : c.getSchoolClass().getName());
    }
}
