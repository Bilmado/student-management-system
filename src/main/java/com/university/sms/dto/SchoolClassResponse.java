package com.university.sms.dto;

import com.university.sms.model.SchoolClass;

public record SchoolClassResponse(Long id, String name, Integer gradeLevel, String academicYear, String room,
                                  Integer capacity, Long classTeacherId, String classTeacherName, long studentCount) {

    public static SchoolClassResponse from(SchoolClass c, long studentCount) {
        return new SchoolClassResponse(c.getId(), c.getName(), c.getGradeLevel(), c.getAcademicYear(), c.getRoom(),
                c.getCapacity(),
                c.getClassTeacher() == null ? null : c.getClassTeacher().getId(),
                c.getClassTeacher() == null ? null : c.getClassTeacher().getFullName(), studentCount);
    }
}
