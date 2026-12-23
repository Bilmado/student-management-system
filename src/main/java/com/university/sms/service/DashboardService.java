package com.university.sms.service;

import com.university.sms.dto.AttendanceTrendPoint;
import com.university.sms.dto.DashboardSummary;
import com.university.sms.dto.FeeSummary;
import com.university.sms.dto.GpaResponse;
import com.university.sms.model.Enrollment;
import com.university.sms.model.SchoolClass;
import com.university.sms.repository.*;
import com.university.sms.util.GradeCalculator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Numbers for the dashboard charts. */
@Service
@Transactional(readOnly = true)
public class DashboardService {

    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;
    private final CourseRepository courseRepository;
    private final SchoolClassRepository classRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final GradeService gradeService;
    private final AttendanceService attendanceService;
    private final FeeService feeService;
    private final RiskService riskService;

    public DashboardService(StudentRepository studentRepository, TeacherRepository teacherRepository,
                            CourseRepository courseRepository, SchoolClassRepository classRepository,
                            EnrollmentRepository enrollmentRepository, GradeService gradeService,
                            AttendanceService attendanceService, FeeService feeService, RiskService riskService) {
        this.studentRepository = studentRepository;
        this.teacherRepository = teacherRepository;
        this.courseRepository = courseRepository;
        this.classRepository = classRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.gradeService = gradeService;
        this.attendanceService = attendanceService;
        this.feeService = feeService;
        this.riskService = riskService;
    }

    public DashboardSummary summary() {
        double avgGpa = studentRepository.findAll().stream().map(gradeService::calculateGpa)
                .filter(g -> g.gradedCourses() > 0).mapToDouble(GpaResponse::gpa).average().orElse(0);
        FeeSummary fees = feeService.summary();
        return new DashboardSummary(studentRepository.count(), teacherRepository.count(), courseRepository.count(),
                classRepository.count(), GradeCalculator.round2(avgGpa), attendanceService.overallRate(),
                riskService.atRiskStudents().size(), fees.totalCollected(), fees.totalOutstanding());
    }

    /** How many grades of each letter (A, B+, ... F) have been given. */
    public Map<String, Long> gradeDistribution() {
        Map<String, Long> dist = new LinkedHashMap<>();
        GradeCalculator.LETTERS.forEach(l -> dist.put(l, 0L));
        for (Enrollment e : enrollmentRepository.findByScoreIsNotNull()) {
            dist.merge(e.getLetterGrade(), 1L, Long::sum);
        }
        return dist;
    }

    public List<AttendanceTrendPoint> attendanceTrend(int days) {
        return attendanceService.trend(days);
    }

    /** Average GPA of each class. */
    public Map<String, Double> averageGpaByClass() {
        Map<String, Double> out = new LinkedHashMap<>();
        for (SchoolClass c : classRepository.findAll()) {
            double avg = studentRepository.findBySchoolClassId(c.getId()).stream().map(gradeService::calculateGpa)
                    .filter(g -> g.gradedCourses() > 0).mapToDouble(GpaResponse::gpa).average().orElse(0);
            out.put(c.getName(), GradeCalculator.round2(avg));
        }
        return out;
    }
}
