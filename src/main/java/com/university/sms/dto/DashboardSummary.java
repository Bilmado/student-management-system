package com.university.sms.dto;

import java.math.BigDecimal;

public record DashboardSummary(long totalStudents, long totalTeachers, long totalCourses, long totalClasses,
                               double averageGpa, double averageAttendance, long atRiskStudents,
                               BigDecimal feesCollected, BigDecimal feesOutstanding) {
}
