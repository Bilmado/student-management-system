package com.university.sms.service;

import com.university.sms.config.AppProperties;
import com.university.sms.dto.AttendanceSummary;
import com.university.sms.dto.GpaResponse;
import com.university.sms.dto.RiskAssessment;
import com.university.sms.exception.ResourceNotFoundException;
import com.university.sms.model.RiskLevel;
import com.university.sms.model.Student;
import com.university.sms.model.StudentStatus;
import com.university.sms.repository.AttendanceRepository;
import com.university.sms.repository.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * At-risk detection. A student gets one "risk factor" for each of:
 * GPA below app.risk.gpa-threshold, attendance below app.attendance.threshold,
 * and failing at least one course (score below app.risk.fail-score).
 * 0 factors = LOW, 1 = MEDIUM, 2 or more (or GPA below 1.0 / attendance below 50%) = HIGH.
 */
@Service
@Transactional(readOnly = true)
public class RiskService {

    private final StudentRepository studentRepository;
    private final AttendanceRepository attendanceRepository;
    private final GradeService gradeService;
    private final AttendanceService attendanceService;
    private final AppProperties props;

    public RiskService(StudentRepository studentRepository, AttendanceRepository attendanceRepository,
                       GradeService gradeService, AttendanceService attendanceService, AppProperties props) {
        this.studentRepository = studentRepository;
        this.attendanceRepository = attendanceRepository;
        this.gradeService = gradeService;
        this.attendanceService = attendanceService;
        this.props = props;
    }

    public RiskAssessment assess(Long studentId) {
        return assess(studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student", studentId)));
    }

    public RiskAssessment assess(Student s) {
        GpaResponse gpa = gradeService.calculateGpa(s);
        AttendanceSummary att = attendanceService.summarize(s, attendanceRepository.findByStudentId(s.getId()));
        List<String> failing = gpa.courses().stream()
                .filter(c -> c.score() != null && c.score() < props.getRisk().getFailScore())
                .map(c -> c.courseCode()).toList();
        return evaluate(s, gpa, att, failing);
    }

    /** Pure rule evaluation, separated so it is easy to unit test. */
    public RiskAssessment evaluate(Student s, GpaResponse gpa, AttendanceSummary att, List<String> failingCourses) {
        List<String> reasons = new ArrayList<>();
        boolean severe = false;
        double gpaLimit = props.getRisk().getGpaThreshold();
        double attLimit = props.getAttendance().getThreshold();
        if (gpa.gradedCourses() > 0 && gpa.gpa() < gpaLimit) {
            reasons.add(String.format("GPA %.2f is below %.2f", gpa.gpa(), gpaLimit));
            severe |= gpa.gpa() < 1.0;
        }
        if (att.total() >= props.getAttendance().getMinRecords() && att.percentage() < attLimit) {
            reasons.add(String.format("Attendance %.1f%% is below %.0f%%", att.percentage(), attLimit));
            severe |= att.percentage() < 50.0;
        }
        if (!failingCourses.isEmpty()) {
            reasons.add("Failing " + failingCourses.size() + " course(s): " + String.join(", ", failingCourses));
        }
        RiskLevel level = reasons.isEmpty() ? RiskLevel.LOW
                : (reasons.size() >= 2 || severe) ? RiskLevel.HIGH : RiskLevel.MEDIUM;
        return new RiskAssessment(s.getId(), s.getFullName(), s.getStudentNumber(),
                s.getSchoolClass() == null ? null : s.getSchoolClass().getName(),
                gpa.gpa(), att.percentage(), failingCourses.size(), level, reasons);
    }

    /** Active students at MEDIUM or HIGH risk, most serious first. */
    public List<RiskAssessment> atRiskStudents() {
        return studentRepository.findAll().stream()
                .filter(s -> s.getStatus() == StudentStatus.ACTIVE)
                .map(this::assess)
                .filter(r -> r.riskLevel() != RiskLevel.LOW)
                .sorted(Comparator.comparing(RiskAssessment::riskLevel).reversed()
                        .thenComparingDouble(RiskAssessment::gpa))
                .toList();
    }
}
