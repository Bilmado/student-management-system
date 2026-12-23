package com.university.sms.service;

import com.university.sms.config.AppProperties;
import com.university.sms.dto.*;
import com.university.sms.exception.BadRequestException;
import com.university.sms.exception.ResourceNotFoundException;
import com.university.sms.model.*;
import com.university.sms.repository.AttendanceRepository;
import com.university.sms.repository.CourseRepository;
import com.university.sms.repository.EnrollmentRepository;
import com.university.sms.repository.StudentRepository;
import com.university.sms.security.AccessGuard;
import com.university.sms.security.SecurityUtils;
import com.university.sms.util.GradeCalculator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Attendance rules:
 * attendance % = (PRESENT + LATE) / (all records - EXCUSED) * 100.
 * When a new record pushes a student below the threshold (default 75%), the student and parent are emailed.
 */
@Service
@Transactional
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final StudentRepository studentRepository;
    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final NotificationService notificationService;
    private final AppProperties props;

    public AttendanceService(AttendanceRepository attendanceRepository, StudentRepository studentRepository,
                             CourseRepository courseRepository, EnrollmentRepository enrollmentRepository,
                             NotificationService notificationService, AppProperties props) {
        this.attendanceRepository = attendanceRepository;
        this.studentRepository = studentRepository;
        this.courseRepository = courseRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.notificationService = notificationService;
        this.props = props;
    }

    public AttendanceResponse record(AttendanceRequest req) {
        Student student = studentRepository.findById(req.studentId())
                .orElseThrow(() -> new ResourceNotFoundException("Student", req.studentId()));
        Course course = courseRepository.findById(req.courseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course", req.courseId()));
        AccessGuard.requireOwnCourse(course);
        return AttendanceResponse.from(save(student, course, req.date(), req.status(), req.remarks()));
    }

    public List<AttendanceResponse> recordBulk(BulkAttendanceRequest req) {
        Course course = courseRepository.findById(req.courseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course", req.courseId()));
        AccessGuard.requireOwnCourse(course);
        List<AttendanceResponse> out = new ArrayList<>();
        for (BulkAttendanceRequest.Entry entry : req.records()) {
            Student student = studentRepository.findById(entry.studentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Student", entry.studentId()));
            out.add(AttendanceResponse.from(save(student, course, req.date(), entry.status(), entry.remarks())));
        }
        return out;
    }

    private Attendance save(Student student, Course course, LocalDate date, AttendanceStatus status, String remarks) {
        if (!enrollmentRepository.existsByStudentIdAndCourseId(student.getId(), course.getId())) {
            throw new BadRequestException(student.getFullName() + " is not enrolled in " + course.getCode());
        }
        AttendanceSummary before = summarize(student, attendanceRepository.findByStudentId(student.getId()));

        // one record per student, course and day: marking again updates it
        Attendance a = attendanceRepository.findByStudentIdAndCourseIdAndDate(student.getId(), course.getId(), date)
                .orElseGet(Attendance::new);
        a.setStudent(student);
        a.setCourse(course);
        a.setDate(date);
        a.setStatus(status);
        a.setRemarks(remarks);
        a.setRecordedBy(SecurityUtils.currentUsername());
        a = attendanceRepository.save(a);

        AttendanceSummary after = summarize(student, attendanceRepository.findByStudentId(student.getId()));
        if (shouldAlert(before, after)) {
            notificationService.notifyLowAttendance(student, after, props.getAttendance().getThreshold());
        }
        return a;
    }

    /** Alert only when the student crosses from OK to below the threshold, so they are not emailed every day. */
    boolean shouldAlert(AttendanceSummary before, AttendanceSummary after) {
        boolean enough = after.total() >= props.getAttendance().getMinRecords();
        boolean wasOk = !before.belowThreshold() || before.total() < props.getAttendance().getMinRecords();
        return enough && after.belowThreshold() && wasOk;
    }

    @Transactional(readOnly = true)
    public AttendanceSummary summary(Long studentId) {
        Student s = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student", studentId));
        return summarize(s, attendanceRepository.findByStudentId(studentId));
    }

    public AttendanceSummary summarize(Student s, List<Attendance> records) {
        Map<AttendanceStatus, Long> counts = records.stream()
                .collect(Collectors.groupingBy(Attendance::getStatus, () -> new EnumMap<>(AttendanceStatus.class),
                        Collectors.counting()));
        long present = counts.getOrDefault(AttendanceStatus.PRESENT, 0L);
        long absent = counts.getOrDefault(AttendanceStatus.ABSENT, 0L);
        long late = counts.getOrDefault(AttendanceStatus.LATE, 0L);
        long excused = counts.getOrDefault(AttendanceStatus.EXCUSED, 0L);
        double pct = percentage(present, late, absent);
        return new AttendanceSummary(s.getId(), s.getFullName(), present, absent, late, excused, records.size(),
                pct, pct < props.getAttendance().getThreshold());
    }

    public static double percentage(long present, long late, long absent) {
        long counted = present + late + absent;
        return counted == 0 ? 100.0 : GradeCalculator.round2((present + late) * 100.0 / counted);
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponse> history(Long studentId) {
        if (!studentRepository.existsById(studentId)) throw new ResourceNotFoundException("Student", studentId);
        return attendanceRepository.findByStudentIdOrderByDateDesc(studentId).stream()
                .map(AttendanceResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponse> register(Long courseId, LocalDate date) {
        return attendanceRepository.findByCourseIdAndDate(courseId, date).stream()
                .map(AttendanceResponse::from).toList();
    }

    /** Active students whose attendance is below the threshold. */
    @Transactional(readOnly = true)
    public List<AttendanceSummary> lowAttendance() {
        return studentRepository.findAll().stream()
                .filter(s -> s.getStatus() == StudentStatus.ACTIVE)
                .map(s -> summarize(s, attendanceRepository.findByStudentId(s.getId())))
                .filter(sum -> sum.belowThreshold() && sum.total() >= props.getAttendance().getMinRecords())
                .sorted(Comparator.comparingDouble(AttendanceSummary::percentage))
                .toList();
    }

    /** Daily attendance rate for the last {@code days} days (days without records are skipped). */
    @Transactional(readOnly = true)
    public List<AttendanceTrendPoint> trend(int days) {
        LocalDate to = LocalDate.now();
        LocalDate from = to.minusDays(Math.max(1, days) - 1L);
        Map<LocalDate, List<Attendance>> byDate = new TreeMap<>(attendanceRepository.findByDateBetween(from, to)
                .stream().collect(Collectors.groupingBy(Attendance::getDate)));
        List<AttendanceTrendPoint> points = new ArrayList<>();
        byDate.forEach((date, list) -> {
            long present = list.stream().filter(a -> a.getStatus() == AttendanceStatus.PRESENT).count();
            long late = list.stream().filter(a -> a.getStatus() == AttendanceStatus.LATE).count();
            long absent = list.stream().filter(a -> a.getStatus() == AttendanceStatus.ABSENT).count();
            points.add(new AttendanceTrendPoint(date, percentage(present, late, absent), list.size()));
        });
        return points;
    }

    /** Overall attendance rate across all records. */
    @Transactional(readOnly = true)
    public double overallRate() {
        List<Attendance> all = attendanceRepository.findAll();
        long present = all.stream().filter(a -> a.getStatus() == AttendanceStatus.PRESENT).count();
        long late = all.stream().filter(a -> a.getStatus() == AttendanceStatus.LATE).count();
        long absent = all.stream().filter(a -> a.getStatus() == AttendanceStatus.ABSENT).count();
        return percentage(present, late, absent);
    }
}
