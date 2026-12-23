package com.university.sms.service;

import com.university.sms.dto.PageResponse;
import com.university.sms.dto.StudentRequest;
import com.university.sms.dto.StudentResponse;
import com.university.sms.exception.ConflictException;
import com.university.sms.exception.ResourceNotFoundException;
import com.university.sms.model.*;
import com.university.sms.repository.SchoolClassRepository;
import com.university.sms.repository.Specs;
import com.university.sms.repository.StudentRepository;
import com.university.sms.repository.UserRepository;
import com.university.sms.security.SecurityUtils;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
public class StudentService {

    private final StudentRepository studentRepository;
    private final SchoolClassRepository classRepository;
    private final UserRepository userRepository;
    private final UserService userService;

    public StudentService(StudentRepository studentRepository, SchoolClassRepository classRepository,
                          UserRepository userRepository, UserService userService) {
        this.studentRepository = studentRepository;
        this.classRepository = classRepository;
        this.userRepository = userRepository;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public PageResponse<StudentResponse> search(String q, Long classId, StudentStatus status, Gender gender,
                                                Pageable pageable) {
        return PageResponse.of(studentRepository.findAll(Specs.students(q, classId, status, gender), pageable),
                StudentResponse::from);
    }

    @Transactional(readOnly = true)
    public StudentResponse get(Long id) {
        return StudentResponse.from(findEntity(id));
    }

    @Transactional(readOnly = true)
    public Student findEntity(Long id) {
        return studentRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Student", id));
    }

    /** For a STUDENT: their own record. For a PARENT: their children. */
    @Transactional(readOnly = true)
    public List<StudentResponse> mine() {
        String me = SecurityUtils.currentUsername();
        if (SecurityUtils.hasRole("PARENT")) {
            return studentRepository.findByParentUsername(me).stream().map(StudentResponse::from).toList();
        }
        return studentRepository.findByUserUsername(me).map(StudentResponse::from).stream().toList();
    }

    public StudentResponse create(StudentRequest req) {
        if (studentRepository.existsByStudentNumber(req.studentNumber())) {
            throw new ConflictException("Student number '" + req.studentNumber() + "' already exists");
        }
        if (studentRepository.existsByEmail(req.email())) {
            throw new ConflictException("A student with email '" + req.email() + "' already exists");
        }
        Student s = new Student();
        apply(s, req);
        if (s.getEnrollmentDate() == null) s.setEnrollmentDate(LocalDate.now());
        if (req.username() != null && !req.username().isBlank()) {
            s.setUser(userService.createAccount(req.username(), req.password(),
                    s.getFullName(), s.getEmail(), Role.STUDENT));
        }
        return StudentResponse.from(studentRepository.save(s));
    }

    public StudentResponse update(Long id, StudentRequest req) {
        Student s = findEntity(id);
        if (studentRepository.existsByStudentNumberAndIdNot(req.studentNumber(), id)) {
            throw new ConflictException("Student number '" + req.studentNumber() + "' already exists");
        }
        if (studentRepository.existsByEmailAndIdNot(req.email(), id)) {
            throw new ConflictException("A student with email '" + req.email() + "' already exists");
        }
        apply(s, req);
        if (s.getUser() == null && req.username() != null && !req.username().isBlank()) {
            s.setUser(userService.createAccount(req.username(), req.password(),
                    s.getFullName(), s.getEmail(), Role.STUDENT));
        }
        return StudentResponse.from(s);
    }

    /** Deletes the student, all their grades, attendance, fees and submissions, and their login account. */
    public void delete(Long id) {
        Student s = findEntity(id);
        User account = s.getUser();
        studentRepository.delete(s);
        studentRepository.flush();
        if (account != null) userRepository.delete(account);
    }

    private void apply(Student s, StudentRequest req) {
        s.setStudentNumber(req.studentNumber().trim());
        s.setFirstName(req.firstName().trim());
        s.setLastName(req.lastName().trim());
        s.setEmail(req.email().trim());
        s.setPhone(req.phone());
        s.setGender(req.gender());
        s.setDateOfBirth(req.dateOfBirth());
        s.setAddress(req.address());
        if (req.enrollmentDate() != null) s.setEnrollmentDate(req.enrollmentDate());
        s.setStatus(req.status() == null ? StudentStatus.ACTIVE : req.status());
        s.setSchoolClass(req.classId() == null ? null : classRepository.findById(req.classId())
                .orElseThrow(() -> new ResourceNotFoundException("Class", req.classId())));
        s.setParent(req.parentUserId() == null ? null : userService.requireRole(req.parentUserId(), Role.PARENT));
    }
}
