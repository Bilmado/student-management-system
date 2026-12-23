package com.university.sms.dto;

import java.util.List;

public record GpaResponse(Long studentId, String studentName, double gpa, int totalCredits, int gradedCourses,
                          List<EnrollmentResponse> courses) {
}
