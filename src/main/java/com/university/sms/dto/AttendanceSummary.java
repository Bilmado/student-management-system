package com.university.sms.dto;

public record AttendanceSummary(Long studentId, String studentName, long present, long absent, long late,
                                long excused, long total, double percentage, boolean belowThreshold) {
}
