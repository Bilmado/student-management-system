package com.university.sms.service;

import com.university.sms.config.AppProperties;
import com.university.sms.dto.AttendanceSummary;
import com.university.sms.dto.GpaResponse;
import com.university.sms.model.RiskLevel;
import com.university.sms.model.Student;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RiskServiceTest {

    private final RiskService service = new RiskService(null, null, null, null, new AppProperties());
    private final Student s = TestData.student(1, "Ann", "Lee");

    private GpaResponse gpa(double v) {
        return new GpaResponse(1L, "Ann Lee", v, 9, 3, List.of());
    }

    private AttendanceSummary att(double pct) {
        return new AttendanceSummary(1L, "Ann Lee", 0, 0, 0, 0, 20, pct, pct < 75);
    }

    @Test
    void goodStudentIsLowRisk() {
        var r = service.evaluate(s, gpa(3.2), att(92), List.of());
        assertThat(r.riskLevel()).isEqualTo(RiskLevel.LOW);
        assertThat(r.reasons()).isEmpty();
    }

    @Test
    void oneFactorIsMediumRisk() {
        var r = service.evaluate(s, gpa(3.0), att(70), List.of());
        assertThat(r.riskLevel()).isEqualTo(RiskLevel.MEDIUM);
        assertThat(r.reasons()).singleElement().asString().contains("Attendance");
    }

    @Test
    void twoFactorsIsHighRisk() {
        var r = service.evaluate(s, gpa(1.8), att(90), List.of("MTH101"));
        assertThat(r.riskLevel()).isEqualTo(RiskLevel.HIGH);
        assertThat(r.failingCourses()).isEqualTo(1);
    }

    @Test
    void verySevereSingleFactorIsHighRisk() {
        assertThat(service.evaluate(s, gpa(3.5), att(40), List.of()).riskLevel()).isEqualTo(RiskLevel.HIGH);
    }

    @Test
    void ungradedStudentIsNotFlaggedForGpa() {
        var noGrades = new GpaResponse(1L, "Ann Lee", 0.0, 0, 0, List.of());
        assertThat(service.evaluate(s, noGrades, att(95), List.of()).riskLevel()).isEqualTo(RiskLevel.LOW);
    }
}
