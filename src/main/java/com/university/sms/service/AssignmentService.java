package com.university.sms.service;

import com.university.sms.dto.AssignmentRequest;
import com.university.sms.dto.AssignmentResponse;
import com.university.sms.dto.SubmissionGradeRequest;
import com.university.sms.dto.SubmissionResponse;
import com.university.sms.exception.BadRequestException;
import com.university.sms.exception.ResourceNotFoundException;
import com.university.sms.model.Assignment;
import com.university.sms.model.Course;
import com.university.sms.model.Student;
import com.university.sms.model.Submission;
import com.university.sms.repository.*;
import com.university.sms.security.AccessGuard;
import com.university.sms.security.SecurityUtils;
import org.springframework.core.io.Resource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class AssignmentService {

    private final AssignmentRepository assignmentRepository;
    private final SubmissionRepository submissionRepository;
    private final CourseRepository courseRepository;
    private final StudentRepository studentRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final FileStorageService storage;
    private final AccessGuard accessGuard;

    public AssignmentService(AssignmentRepository assignmentRepository, SubmissionRepository submissionRepository,
                             CourseRepository courseRepository, StudentRepository studentRepository,
                             EnrollmentRepository enrollmentRepository, FileStorageService storage,
                             AccessGuard accessGuard) {
        this.assignmentRepository = assignmentRepository;
        this.submissionRepository = submissionRepository;
        this.courseRepository = courseRepository;
        this.studentRepository = studentRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.storage = storage;
        this.accessGuard = accessGuard;
    }

    public AssignmentResponse create(AssignmentRequest req) {
        Assignment a = new Assignment();
        apply(a, req);
        return AssignmentResponse.from(assignmentRepository.save(a));
    }

    public AssignmentResponse update(Long id, AssignmentRequest req) {
        Assignment a = findEntity(id);
        AccessGuard.requireOwnCourse(a.getCourse());
        apply(a, req);
        return AssignmentResponse.from(a);
    }

    public void delete(Long id) {
        Assignment a = findEntity(id);
        AccessGuard.requireOwnCourse(a.getCourse());
        a.getSubmissions().forEach(s -> storage.delete(s.getStoredFileName()));
        assignmentRepository.delete(a);
    }

    @Transactional(readOnly = true)
    public AssignmentResponse get(Long id) {
        return AssignmentResponse.from(findEntity(id));
    }

    @Transactional(readOnly = true)
    public List<AssignmentResponse> list(Long courseId) {
        List<Assignment> list = courseId == null ? assignmentRepository.findAllByOrderByDueDateAsc()
                : assignmentRepository.findByCourseIdOrderByDueDateAsc(courseId);
        return list.stream().map(AssignmentResponse::from).toList();
    }

    /**
     * Uploads a file for an assignment. A logged-in STUDENT always submits for themself;
     * an admin or teacher must pass studentId. Submitting again replaces the previous file.
     */
    public SubmissionResponse submit(Long assignmentId, MultipartFile file, Long studentId) {
        Assignment a = findEntity(assignmentId);
        Student student;
        if (SecurityUtils.hasRole("STUDENT")) {
            student = studentRepository.findByUserUsername(SecurityUtils.currentUsername())
                    .orElseThrow(() -> new BadRequestException("Your account is not linked to a student record"));
        } else {
            AccessGuard.requireOwnCourse(a.getCourse());
            if (studentId == null) throw new BadRequestException("studentId is required when submitting for a student");
            student = studentRepository.findById(studentId)
                    .orElseThrow(() -> new ResourceNotFoundException("Student", studentId));
        }
        if (!enrollmentRepository.existsByStudentIdAndCourseId(student.getId(), a.getCourse().getId())) {
            throw new BadRequestException(student.getFullName() + " is not enrolled in " + a.getCourse().getCode());
        }
        String stored = storage.store(file);
        Submission s = submissionRepository.findByAssignmentIdAndStudentId(assignmentId, student.getId())
                .orElseGet(Submission::new);
        if (s.getStoredFileName() != null) storage.delete(s.getStoredFileName());
        s.setAssignment(a);
        s.setStudent(student);
        s.setOriginalFileName(file.getOriginalFilename());
        s.setStoredFileName(stored);
        s.setContentType(file.getContentType());
        s.setFileSize(file.getSize());
        s.setSubmittedAt(LocalDateTime.now());
        s.setLate(s.getSubmittedAt().isAfter(a.getDueDate()));
        s.setMarks(null);
        s.setFeedback(null);
        return SubmissionResponse.from(submissionRepository.save(s));
    }

    @Transactional(readOnly = true)
    public List<SubmissionResponse> submissions(Long assignmentId) {
        findEntity(assignmentId);
        return submissionRepository.findByAssignmentId(assignmentId).stream().map(SubmissionResponse::from).toList();
    }

    /** The files one student has handed in, with marks and feedback. */
    @Transactional(readOnly = true)
    public List<SubmissionResponse> submissionsByStudent(Long studentId) {
        if (!studentRepository.existsById(studentId)) throw new ResourceNotFoundException("Student", studentId);
        return submissionRepository.findByStudentId(studentId).stream().map(SubmissionResponse::from).toList();
    }

    public SubmissionResponse grade(Long submissionId, SubmissionGradeRequest req) {
        Submission s = findSubmission(submissionId);
        AccessGuard.requireOwnCourse(s.getAssignment().getCourse());
        if (req.marks() > s.getAssignment().getMaxMarks()) {
            throw new BadRequestException("marks cannot exceed the assignment maximum of " + s.getAssignment().getMaxMarks());
        }
        s.setMarks(req.marks());
        s.setFeedback(req.feedback());
        return SubmissionResponse.from(s);
    }

    @Transactional(readOnly = true)
    public Submission findSubmission(Long id) {
        return submissionRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Submission", id));
    }

    @Transactional(readOnly = true)
    public Resource download(Submission s) {
        if (!accessGuard.canViewStudent(s.getStudent().getId())) {
            throw new AccessDeniedException("Not your submission");
        }
        return storage.load(s.getStoredFileName());
    }

    private Assignment findEntity(Long id) {
        return assignmentRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Assignment", id));
    }

    private void apply(Assignment a, AssignmentRequest req) {
        Course course = courseRepository.findById(req.courseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course", req.courseId()));
        AccessGuard.requireOwnCourse(course);
        a.setCourse(course);
        a.setTitle(req.title().trim());
        a.setDescription(req.description());
        a.setDueDate(req.dueDate());
        a.setMaxMarks(req.maxMarks());
    }
}
