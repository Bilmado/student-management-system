package com.university.sms.service;

import com.university.sms.dto.EnrollmentResponse;
import com.university.sms.dto.GpaResponse;
import com.university.sms.dto.RankingEntry;
import com.university.sms.exception.ResourceNotFoundException;
import com.university.sms.model.Course;
import com.university.sms.model.Enrollment;
import com.university.sms.model.Student;
import com.university.sms.repository.CourseRepository;
import com.university.sms.repository.EnrollmentRepository;
import com.university.sms.repository.SchoolClassRepository;
import com.university.sms.repository.StudentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static com.university.sms.service.TestData.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GradeServiceTest {

    @Mock EnrollmentRepository enrollmentRepository;
    @Mock StudentRepository studentRepository;
    @Mock SchoolClassRepository classRepository;
    @Mock CourseRepository courseRepository;
    @Mock NotificationService notificationService;
    @InjectMocks GradeService gradeService;

    @Test
    void recordGradeSetsLetterAndPointsAndNotifies() {
        Enrollment e = enrollment(1, student(1, "Ann", "Lee"), course(1, "CSC101", 3), null);
        when(enrollmentRepository.findById(1L)).thenReturn(Optional.of(e));

        EnrollmentResponse r = gradeService.recordGrade(1L, 86.0);

        assertThat(r.letterGrade()).isEqualTo("B+");
        assertThat(r.gradePoint()).isEqualTo(3.5);
        assertThat(e.getGradedAt()).isNotNull();
        verify(enrollmentRepository).save(e);
        verify(notificationService).notifyResult(e);
    }

    @Test
    void recordGradeForUnknownEnrollmentFails() {
        when(enrollmentRepository.findById(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> gradeService.recordGrade(9L, 50.0)).isInstanceOf(ResourceNotFoundException.class);
        verifyNoInteractions(notificationService);
    }

    @Test
    void gpaIsCreditWeightedAndIgnoresUngradedCourses() {
        Student s = student(1, "Ann", "Lee");
        Course math = course(1, "MTH", 4), cs = course(2, "CSC", 2), art = course(3, "ART", 3),
                phy = course(4, "PHY", 2);
        when(enrollmentRepository.findByStudentId(1L)).thenReturn(List.of(
                enrollment(1, s, math, 95.0),   // A 4.0 x4
                enrollment(2, s, cs, 72.0),     // C 2.0 x2
                enrollment(3, s, art, null),    // not graded yet
                enrollment(4, s, phy, 40.0)));  // F 0.0 x2: lowers the GPA, earns no credits

        GpaResponse gpa = gradeService.calculateGpa(s);

        assertThat(gpa.gpa()).isEqualTo(2.5);
        assertThat(gpa.totalCredits()).isEqualTo(6);
        assertThat(gpa.gradedCourses()).isEqualTo(3);
        assertThat(gpa.courses()).hasSize(4);
    }

    @Test
    void classRankingOrdersByGpaWithTies() {
        Student a = student(1, "Ann", "A"), b = student(2, "Ben", "B"), c = student(3, "Cal", "C");
        Course co = course(1, "CSC", 3);
        when(classRepository.existsById(5L)).thenReturn(true);
        when(studentRepository.findBySchoolClassId(5L)).thenReturn(List.of(a, b, c));
        when(enrollmentRepository.findByStudentId(1L)).thenReturn(List.of(enrollment(1, a, co, 81.0)));
        when(enrollmentRepository.findByStudentId(2L)).thenReturn(List.of(enrollment(2, b, co, 95.0)));
        when(enrollmentRepository.findByStudentId(3L)).thenReturn(List.of(enrollment(3, c, co, 82.0)));
        when(studentRepository.getReferenceById(anyLong())).thenAnswer(inv ->
                List.of(a, b, c).stream().filter(s -> s.getId().equals(inv.getArgument(0))).findFirst().orElseThrow());

        List<RankingEntry> ranking = gradeService.classRanking(5L);

        assertThat(ranking).extracting(RankingEntry::studentName).containsExactly("Ben B", "Ann A", "Cal C");
        assertThat(ranking).extracting(RankingEntry::rank).containsExactly(1, 2, 2); // 81 and 82 are both B = 3.0
    }

    @Test
    void courseRankingUsesScores() {
        Course co = course(1, "CSC", 3);
        when(courseRepository.existsById(1L)).thenReturn(true);
        when(enrollmentRepository.findByCourseId(1L)).thenReturn(List.of(
                enrollment(1, student(1, "Ann", "A"), co, 70.0),
                enrollment(2, student(2, "Ben", "B"), co, 90.0),
                enrollment(3, student(3, "Cal", "C"), co, null)));

        assertThat(gradeService.courseRanking(1L)).extracting(RankingEntry::value).containsExactly(90.0, 70.0);
    }
}
