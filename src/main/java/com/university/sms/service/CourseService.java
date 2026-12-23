package com.university.sms.service;

import com.university.sms.dto.CourseRequest;
import com.university.sms.dto.CourseResponse;
import com.university.sms.dto.PageResponse;
import com.university.sms.exception.ConflictException;
import com.university.sms.exception.ResourceNotFoundException;
import com.university.sms.model.Course;
import com.university.sms.repository.CourseRepository;
import com.university.sms.repository.SchoolClassRepository;
import com.university.sms.repository.Specs;
import com.university.sms.repository.TeacherRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CourseService {

    private final CourseRepository courseRepository;
    private final TeacherRepository teacherRepository;
    private final SchoolClassRepository classRepository;

    public CourseService(CourseRepository courseRepository, TeacherRepository teacherRepository,
                         SchoolClassRepository classRepository) {
        this.courseRepository = courseRepository;
        this.teacherRepository = teacherRepository;
        this.classRepository = classRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<CourseResponse> search(String q, Long teacherId, Long classId, Integer credits,
                                               Pageable pageable) {
        return PageResponse.of(courseRepository.findAll(Specs.courses(q, teacherId, classId, credits), pageable),
                CourseResponse::from);
    }

    @Transactional(readOnly = true)
    public CourseResponse get(Long id) {
        return CourseResponse.from(findEntity(id));
    }

    @Transactional(readOnly = true)
    public Course findEntity(Long id) {
        return courseRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Course", id));
    }

    public CourseResponse create(CourseRequest req) {
        if (courseRepository.existsByCodeIgnoreCase(req.code().trim())) {
            throw new ConflictException("Course code '" + req.code() + "' already exists");
        }
        Course c = new Course();
        apply(c, req);
        return CourseResponse.from(courseRepository.save(c));
    }

    public CourseResponse update(Long id, CourseRequest req) {
        Course c = findEntity(id);
        if (courseRepository.existsByCodeIgnoreCaseAndIdNot(req.code().trim(), id)) {
            throw new ConflictException("Course code '" + req.code() + "' already exists");
        }
        apply(c, req);
        return CourseResponse.from(c);
    }

    /** Deletes the course together with its enrollments, grades, attendance, timetable slots, exams and assignments. */
    public void delete(Long id) {
        courseRepository.delete(findEntity(id));
    }

    private void apply(Course c, CourseRequest req) {
        c.setCode(req.code().trim().toUpperCase());
        c.setTitle(req.title().trim());
        c.setDescription(req.description());
        c.setCredits(req.credits());
        c.setTeacher(req.teacherId() == null ? null : teacherRepository.findById(req.teacherId())
                .orElseThrow(() -> new ResourceNotFoundException("Teacher", req.teacherId())));
        c.setSchoolClass(req.classId() == null ? null : classRepository.findById(req.classId())
                .orElseThrow(() -> new ResourceNotFoundException("Class", req.classId())));
    }
}
