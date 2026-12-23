package com.university.sms.service;

import com.university.sms.security.SecurityUtils;
import com.university.sms.dto.PageResponse;
import com.university.sms.dto.TeacherRequest;
import com.university.sms.dto.TeacherResponse;
import com.university.sms.exception.ConflictException;
import com.university.sms.exception.ResourceNotFoundException;
import com.university.sms.model.Role;
import com.university.sms.model.Teacher;
import com.university.sms.model.User;
import com.university.sms.repository.*;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class TeacherService {

    private final TeacherRepository teacherRepository;
    private final CourseRepository courseRepository;
    private final SchoolClassRepository classRepository;
    private final TimetableEntryRepository timetableRepository;
    private final UserRepository userRepository;
    private final UserService userService;

    public TeacherService(TeacherRepository teacherRepository, CourseRepository courseRepository,
                          SchoolClassRepository classRepository, TimetableEntryRepository timetableRepository,
                          UserRepository userRepository, UserService userService) {
        this.teacherRepository = teacherRepository;
        this.courseRepository = courseRepository;
        this.classRepository = classRepository;
        this.timetableRepository = timetableRepository;
        this.userRepository = userRepository;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public PageResponse<TeacherResponse> search(String q, String department, Pageable pageable) {
        return PageResponse.of(teacherRepository.findAll(Specs.teachers(q, department), pageable),
                TeacherResponse::from);
    }

    @Transactional(readOnly = true)
    public TeacherResponse get(Long id) {
        return TeacherResponse.from(findEntity(id));
    }

    /** The record linked to the logged-in teacher's account. */
    @Transactional(readOnly = true)
    public TeacherResponse me() {
        return teacherRepository.findByUserUsername(SecurityUtils.currentUsername()).map(TeacherResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Your account is not linked to a teacher record"));
    }

    @Transactional(readOnly = true)
    public Teacher findEntity(Long id) {
        return teacherRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Teacher", id));
    }

    public TeacherResponse create(TeacherRequest req) {
        if (teacherRepository.existsByStaffNumber(req.staffNumber())) {
            throw new ConflictException("Staff number '" + req.staffNumber() + "' already exists");
        }
        if (teacherRepository.existsByEmail(req.email())) {
            throw new ConflictException("A teacher with email '" + req.email() + "' already exists");
        }
        Teacher t = new Teacher();
        apply(t, req);
        if (req.username() != null && !req.username().isBlank()) {
            t.setUser(userService.createAccount(req.username(), req.password(),
                    t.getFullName(), t.getEmail(), Role.TEACHER));
        }
        return TeacherResponse.from(teacherRepository.save(t));
    }

    public TeacherResponse update(Long id, TeacherRequest req) {
        Teacher t = findEntity(id);
        if (teacherRepository.existsByStaffNumberAndIdNot(req.staffNumber(), id)) {
            throw new ConflictException("Staff number '" + req.staffNumber() + "' already exists");
        }
        if (teacherRepository.existsByEmailAndIdNot(req.email(), id)) {
            throw new ConflictException("A teacher with email '" + req.email() + "' already exists");
        }
        apply(t, req);
        if (t.getUser() == null && req.username() != null && !req.username().isBlank()) {
            t.setUser(userService.createAccount(req.username(), req.password(),
                    t.getFullName(), t.getEmail(), Role.TEACHER));
        }
        return TeacherResponse.from(t);
    }

    public void delete(Long id) {
        Teacher t = findEntity(id);
        if (courseRepository.existsByTeacherId(id)) {
            throw new ConflictException("Teacher " + t.getFullName()
                    + " still teaches courses. Reassign those courses to another teacher first.");
        }
        classRepository.findByClassTeacherId(id).forEach(c -> c.setClassTeacher(null));
        timetableRepository.findByTeacherIdOrderByDayOfWeekAscStartTimeAsc(id).forEach(e -> e.setTeacher(null));
        User account = t.getUser();
        teacherRepository.delete(t);
        teacherRepository.flush();
        if (account != null) userRepository.delete(account);
    }

    private void apply(Teacher t, TeacherRequest req) {
        t.setStaffNumber(req.staffNumber().trim());
        t.setFirstName(req.firstName().trim());
        t.setLastName(req.lastName().trim());
        t.setEmail(req.email().trim());
        t.setPhone(req.phone());
        t.setDepartment(req.department());
        t.setHireDate(req.hireDate());
    }
}
