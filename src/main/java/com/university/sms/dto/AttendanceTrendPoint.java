package com.university.sms.dto;

import java.time.LocalDate;

public record AttendanceTrendPoint(LocalDate date, double rate, long records) {
}
