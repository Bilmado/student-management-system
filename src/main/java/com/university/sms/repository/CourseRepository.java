package com.university.sms.repository;

import com.university.sms.model.Course;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface CourseRepository extends JpaRepository<Course, Long>, JpaSpecificationExecutor<Course> {
    boolean existsByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);
    List<Course> findBySchoolClassId(Long classId);
    List<Course> findByTeacherId(Long teacherId);
    boolean existsByTeacherId(Long teacherId);
}
