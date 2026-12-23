package com.university.sms.service;

import com.university.sms.dto.EnrollmentRequest;
import com.university.sms.dto.EnrollmentResponse;
import com.university.sms.exception.BadRequestException;
import com.university.sms.exception.ConflictException;
import com.university.sms.exception.ResourceNotFoundException;
import com.university.sms.model.Course;
import com.university.sms.model.Enrollment;
import com.university.sms.model.Student;
import com.university.sms.model.StudentStatus;
import com.university.sms.repository.CourseRepository;
import com.university.sms.repository.EnrollmentRepository;
import com.university.sms.repository.StudentRepository;
import com.university.sms.security.AccessGuard;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final StudentRepository studentRepository;
    private final CourseRepository courseRepository;

    public EnrollmentService(EnrollmentRepository enrollmentRepository, StudentRepository studentRepository,
                             CourseRepository courseRepository) {
        this.enrollmentRepository = enrollmentRepository;
        this.studentRepository = studentRepository;
        this.courseRepository = courseRepository;
    }

    public EnrollmentResponse enroll(EnrollmentRequest req) {
        Student student = studentRepository.findById(req.studentId())
                .orElseThrow(() -> new ResourceNotFoundException("Student", req.studentId()));
        Course course = courseRepository.findById(req.courseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course", req.courseId()));
        AccessGuard.requireOwnCourse(course);
        if (student.getStatus() != StudentStatus.ACTIVE) {
            throw new BadRequestException("Only ACTIVE students can be enrolled (student is " + student.getStatus() + ")");
        }
        if (enrollmentRepository.existsByStudentIdAndCourseId(student.getId(), course.getId())) {
            throw new ConflictException(student.getFullName() + " is already enrolled in " + course.getCode());
        }
        return EnrollmentResponse.from(enrollmentRepository.save(new Enrollment(student, course)));
    }

    public void unenroll(Long enrollmentId) {
        Enrollment e = findEntity(enrollmentId);
        AccessGuard.requireOwnCourse(e.getCourse());
        enrollmentRepository.delete(e);
    }

    @Transactional(readOnly = true)
    public Enrollment findEntity(Long id) {
        return enrollmentRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Enrollment", id));
    }

    @Transactional(readOnly = true)
    public List<EnrollmentResponse> byStudent(Long studentId) {
        if (!studentRepository.existsById(studentId)) throw new ResourceNotFoundException("Student", studentId);
        return enrollmentRepository.findByStudentId(studentId).stream().map(EnrollmentResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<EnrollmentResponse> byCourse(Long courseId) {
        if (!courseRepository.existsById(courseId)) throw new ResourceNotFoundException("Course", courseId);
        return enrollmentRepository.findByCourseId(courseId).stream().map(EnrollmentResponse::from).toList();
    }
}
