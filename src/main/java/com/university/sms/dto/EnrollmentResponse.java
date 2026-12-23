package com.university.sms.dto;

import com.university.sms.model.Enrollment;

import java.time.LocalDate;

public record EnrollmentResponse(Long id, Long studentId, String studentName, Long courseId, String courseCode,
                                 String courseTitle, Integer credits, LocalDate enrolledOn, Double score,
                                 String letterGrade, Double gradePoint) {

    public static EnrollmentResponse from(Enrollment e) {
        return new EnrollmentResponse(e.getId(), e.getStudent().getId(), e.getStudent().getFullName(),
                e.getCourse().getId(), e.getCourse().getCode(), e.getCourse().getTitle(), e.getCourse().getCredits(),
                e.getEnrolledOn(), e.getScore(), e.getLetterGrade(), e.getGradePoint());
    }
}
