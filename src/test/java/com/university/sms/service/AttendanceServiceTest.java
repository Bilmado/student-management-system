package com.university.sms.service;

import com.university.sms.config.AppProperties;
import com.university.sms.dto.AttendanceRequest;
import com.university.sms.dto.AttendanceSummary;
import com.university.sms.exception.BadRequestException;
import com.university.sms.model.*;
import com.university.sms.repository.AttendanceRepository;
import com.university.sms.repository.CourseRepository;
import com.university.sms.repository.EnrollmentRepository;
import com.university.sms.repository.StudentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static com.university.sms.service.TestData.course;
import static com.university.sms.service.TestData.student;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AttendanceServiceTest {

    @Mock AttendanceRepository attendanceRepository;
    @Mock StudentRepository studentRepository;
    @Mock CourseRepository courseRepository;
    @Mock EnrollmentRepository enrollmentRepository;
    @Mock NotificationService notificationService;
    AttendanceService service;
    Student student;
    Course course;

    @BeforeEach
    void setUp() {
        service = new AttendanceService(attendanceRepository, studentRepository, courseRepository,
                enrollmentRepository, notificationService, new AppProperties());
        student = student(1, "Ann", "Lee");
        course = course(1, "CSC101", 3);
    }

    private Attendance rec(AttendanceStatus st, int daysAgo) {
        Attendance a = new Attendance();
        a.setStudent(student);
        a.setCourse(course);
        a.setStatus(st);
        a.setDate(LocalDate.now().minusDays(daysAgo));
        return a;
    }

    @Test
    void percentageCountsLateAsAttendedAndIgnoresExcused() {
        assertThat(AttendanceService.percentage(6, 1, 1)).isEqualTo(87.5);
        assertThat(AttendanceService.percentage(0, 0, 0)).isEqualTo(100.0);

        AttendanceSummary s = service.summarize(student, List.of(rec(AttendanceStatus.PRESENT, 1),
                rec(AttendanceStatus.ABSENT, 2), rec(AttendanceStatus.EXCUSED, 3), rec(AttendanceStatus.LATE, 4)));
        assertThat(s.percentage()).isEqualTo(66.67);
        assertThat(s.belowThreshold()).isTrue();
        assertThat(s.total()).isEqualTo(4);
    }

    @Test
    void alertsWhenStudentFallsBelowThreshold() {
        // 3 present + 1 absent = 75% (OK). One more absence -> 60% (below 75%) -> alert.
        List<Attendance> history = new ArrayList<>(List.of(rec(AttendanceStatus.PRESENT, 4),
                rec(AttendanceStatus.PRESENT, 3), rec(AttendanceStatus.PRESENT, 2), rec(AttendanceStatus.ABSENT, 1)));
        when(studentRepository.findById(1L)).thenReturn(Optional.of(student));
        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));
        when(enrollmentRepository.existsByStudentIdAndCourseId(1L, 1L)).thenReturn(true);
        when(attendanceRepository.findByStudentIdAndCourseIdAndDate(anyLong(), anyLong(), any())).thenReturn(Optional.empty());
        when(attendanceRepository.findByStudentId(1L)).thenAnswer(inv -> new ArrayList<>(history));
        when(attendanceRepository.save(any())).thenAnswer(inv -> {
            history.add(inv.getArgument(0));
            return inv.getArgument(0);
        });

        service.record(new AttendanceRequest(1L, 1L, LocalDate.now(), AttendanceStatus.ABSENT, null));

        verify(notificationService).notifyLowAttendance(eq(student),
                argThat(sum -> sum.percentage() == 60.0 && sum.belowThreshold()), eq(75.0));
    }

    @Test
    void doesNotAlertAgainWhenAlreadyBelowThreshold() {
        AttendanceSummary before = new AttendanceSummary(1L, "x", 2, 3, 0, 0, 5, 40, true);
        AttendanceSummary after = new AttendanceSummary(1L, "x", 2, 4, 0, 0, 6, 33.3, true);
        assertThat(service.shouldAlert(before, after)).isFalse();
    }

    @Test
    void doesNotAlertBeforeMinimumRecords() {
        AttendanceSummary before = new AttendanceSummary(1L, "x", 1, 0, 0, 0, 1, 100, false);
        AttendanceSummary after = new AttendanceSummary(1L, "x", 1, 1, 0, 0, 2, 50, true);
        assertThat(service.shouldAlert(before, after)).isFalse();
    }

    @Test
    void rejectsAttendanceForStudentNotEnrolled() {
        when(studentRepository.findById(1L)).thenReturn(Optional.of(student));
        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));
        when(enrollmentRepository.existsByStudentIdAndCourseId(1L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> service.record(new AttendanceRequest(1L, 1L, LocalDate.now(), AttendanceStatus.PRESENT, null)))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("not enrolled");
        verify(attendanceRepository, never()).save(any());
    }
}
