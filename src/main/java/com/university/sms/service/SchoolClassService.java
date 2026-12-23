package com.university.sms.service;

import com.university.sms.dto.PageResponse;
import com.university.sms.dto.SchoolClassRequest;
import com.university.sms.dto.SchoolClassResponse;
import com.university.sms.dto.StudentResponse;
import com.university.sms.exception.ConflictException;
import com.university.sms.exception.ResourceNotFoundException;
import com.university.sms.model.SchoolClass;
import com.university.sms.repository.*;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class SchoolClassService {

    private final SchoolClassRepository classRepository;
    private final TeacherRepository teacherRepository;
    private final StudentRepository studentRepository;
    private final CourseRepository courseRepository;

    public SchoolClassService(SchoolClassRepository classRepository, TeacherRepository teacherRepository,
                              StudentRepository studentRepository, CourseRepository courseRepository) {
        this.classRepository = classRepository;
        this.teacherRepository = teacherRepository;
        this.studentRepository = studentRepository;
        this.courseRepository = courseRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<SchoolClassResponse> search(String q, Integer gradeLevel, String academicYear,
                                                    Pageable pageable) {
        return PageResponse.of(classRepository.findAll(Specs.classes(q, gradeLevel, academicYear), pageable),
                this::toResponse);
    }

    @Transactional(readOnly = true)
    public SchoolClassResponse get(Long id) {
        return toResponse(findEntity(id));
    }

    @Transactional(readOnly = true)
    public SchoolClass findEntity(Long id) {
        return classRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Class", id));
    }

    @Transactional(readOnly = true)
    public List<StudentResponse> students(Long id) {
        findEntity(id);
        return studentRepository.findBySchoolClassId(id).stream().map(StudentResponse::from).toList();
    }

    public SchoolClassResponse create(SchoolClassRequest req) {
        if (classRepository.existsByNameIgnoreCase(req.name().trim())) {
            throw new ConflictException("A class named '" + req.name() + "' already exists");
        }
        SchoolClass c = new SchoolClass();
        apply(c, req);
        return toResponse(classRepository.save(c));
    }

    public SchoolClassResponse update(Long id, SchoolClassRequest req) {
        SchoolClass c = findEntity(id);
        if (classRepository.existsByNameIgnoreCaseAndIdNot(req.name().trim(), id)) {
            throw new ConflictException("A class named '" + req.name() + "' already exists");
        }
        long count = studentRepository.countBySchoolClassId(id);
        if (req.capacity() != null && req.capacity() < count) {
            throw new ConflictException("Capacity " + req.capacity() + " is below the " + count
                    + " students already in this class");
        }
        apply(c, req);
        return toResponse(c);
    }

    public void delete(Long id) {
        SchoolClass c = findEntity(id);
        long count = studentRepository.countBySchoolClassId(id);
        if (count > 0) {
            throw new ConflictException("Class '" + c.getName() + "' still has " + count
                    + " student(s). Move them to another class first.");
        }
        courseRepository.findBySchoolClassId(id).forEach(course -> course.setSchoolClass(null));
        classRepository.delete(c);
    }

    private void apply(SchoolClass c, SchoolClassRequest req) {
        c.setName(req.name().trim());
        c.setGradeLevel(req.gradeLevel());
        c.setAcademicYear(req.academicYear().trim());
        c.setRoom(req.room());
        c.setCapacity(req.capacity());
        c.setClassTeacher(req.classTeacherId() == null ? null : teacherRepository.findById(req.classTeacherId())
                .orElseThrow(() -> new ResourceNotFoundException("Teacher", req.classTeacherId())));
    }

    private SchoolClassResponse toResponse(SchoolClass c) {
        return SchoolClassResponse.from(c, studentRepository.countBySchoolClassId(c.getId()));
    }
}
