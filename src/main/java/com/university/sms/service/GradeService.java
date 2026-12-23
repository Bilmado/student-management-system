package com.university.sms.service;

import com.university.sms.dto.EnrollmentResponse;
import com.university.sms.dto.GpaResponse;
import com.university.sms.dto.RankingEntry;
import com.university.sms.exception.ResourceNotFoundException;
import com.university.sms.model.Enrollment;
import com.university.sms.model.Student;
import com.university.sms.repository.CourseRepository;
import com.university.sms.repository.EnrollmentRepository;
import com.university.sms.repository.SchoolClassRepository;
import com.university.sms.repository.StudentRepository;
import com.university.sms.security.AccessGuard;
import com.university.sms.util.GradeCalculator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/** Grade entry, automatic GPA calculation and rankings. */
@Service
@Transactional
public class GradeService {

    private final EnrollmentRepository enrollmentRepository;
    private final StudentRepository studentRepository;
    private final SchoolClassRepository classRepository;
    private final CourseRepository courseRepository;
    private final NotificationService notificationService;

    public GradeService(EnrollmentRepository enrollmentRepository, StudentRepository studentRepository,
                        SchoolClassRepository classRepository, CourseRepository courseRepository,
                        NotificationService notificationService) {
        this.enrollmentRepository = enrollmentRepository;
        this.studentRepository = studentRepository;
        this.classRepository = classRepository;
        this.courseRepository = courseRepository;
        this.notificationService = notificationService;
    }

    /** Saves a score (0-100), derives letter grade + grade point and emails the student / parent. */
    public EnrollmentResponse recordGrade(Long enrollmentId, double score) {
        Enrollment e = enrollmentRepository.findById(enrollmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Enrollment", enrollmentId));
        AccessGuard.requireOwnCourse(e.getCourse());
        applyScore(e, score);
        enrollmentRepository.save(e);
        notificationService.notifyResult(e);
        return EnrollmentResponse.from(e);
    }

    public static void applyScore(Enrollment e, double score) {
        e.setScore(score);
        e.setLetterGrade(GradeCalculator.letterGrade(score));
        e.setGradePoint(GradeCalculator.gradePoint(score));
        e.setGradedAt(LocalDateTime.now());
    }

    @Transactional(readOnly = true)
    public GpaResponse calculateGpa(Long studentId) {
        Student s = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student", studentId));
        return calculateGpa(s);
    }

    @Transactional(readOnly = true)
    public GpaResponse calculateGpa(Student s) {
        List<Enrollment> all = enrollmentRepository.findByStudentId(s.getId());
        List<Enrollment> graded = all.stream().filter(e -> e.getGradePoint() != null).toList();
        double gpa = GradeCalculator.weightedGpa(graded.stream()
                .map(e -> new double[]{e.getCourse().getCredits(), e.getGradePoint()}).toList());
        // failed courses (F = 0 points) count in the GPA but earn no credits
        int creditsEarned = graded.stream().filter(e -> e.getGradePoint() > 0)
                .mapToInt(e -> e.getCourse().getCredits()).sum();
        return new GpaResponse(s.getId(), s.getFullName(), gpa, creditsEarned, graded.size(),
                all.stream().map(EnrollmentResponse::from).toList());
    }

    /** Students of a class ordered by GPA (only students with at least one graded course). */
    @Transactional(readOnly = true)
    public List<RankingEntry> classRanking(Long classId) {
        if (!classRepository.existsById(classId)) throw new ResourceNotFoundException("Class", classId);
        List<GpaResponse> gpas = studentRepository.findBySchoolClassId(classId).stream()
                .map(this::calculateGpa).filter(g -> g.gradedCourses() > 0).toList();
        return GradeCalculator.rank(gpas, GpaResponse::gpa).stream()
                .map(r -> {
                    Student s = studentRepository.getReferenceById(r.item().studentId());
                    return new RankingEntry(r.rank(), s.getId(), s.getFullName(), s.getStudentNumber(), r.item().gpa());
                }).toList();
    }

    /** Students of a course ordered by score. */
    @Transactional(readOnly = true)
    public List<RankingEntry> courseRanking(Long courseId) {
        if (!courseRepository.existsById(courseId)) throw new ResourceNotFoundException("Course", courseId);
        List<Enrollment> graded = enrollmentRepository.findByCourseId(courseId).stream()
                .filter(e -> e.getScore() != null).toList();
        return GradeCalculator.rank(graded, Enrollment::getScore).stream()
                .map(r -> new RankingEntry(r.rank(), r.item().getStudent().getId(), r.item().getStudent().getFullName(),
                        r.item().getStudent().getStudentNumber(), r.item().getScore()))
                .toList();
    }

    /** Rank of one student in their class, or null if not ranked. */
    @Transactional(readOnly = true)
    public Integer classRankOf(Student s) {
        if (s.getSchoolClass() == null) return null;
        return classRanking(s.getSchoolClass().getId()).stream()
                .filter(r -> r.studentId().equals(s.getId())).map(RankingEntry::rank).findFirst().orElse(null);
    }
}
