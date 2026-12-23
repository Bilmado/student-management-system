package com.university.sms.repository;

import com.university.sms.model.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long>, JpaSpecificationExecutor<Student> {
    boolean existsByStudentNumber(String studentNumber);
    boolean existsByEmail(String email);
    boolean existsByEmailAndIdNot(String email, Long id);
    boolean existsByStudentNumberAndIdNot(String studentNumber, Long id);
    List<Student> findBySchoolClassId(Long classId);
    Optional<Student> findByUserUsername(String username);
    List<Student> findByParentUsername(String username);
    Optional<Student> findByUserId(Long userId);
    List<Student> findByParentId(Long parentUserId);
    long countBySchoolClassId(Long classId);
}
