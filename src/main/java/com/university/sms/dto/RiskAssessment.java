package com.university.sms.dto;

import com.university.sms.model.RiskLevel;

import java.util.List;

public record RiskAssessment(Long studentId, String studentName, String studentNumber, String className, double gpa,
                             double attendancePercentage, int failingCourses, RiskLevel riskLevel,
                             List<String> reasons) {
}
