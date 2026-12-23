package com.university.sms.repository;

import com.university.sms.model.Teacher;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface TeacherRepository extends JpaRepository<Teacher, Long>, JpaSpecificationExecutor<Teacher> {
    boolean existsByStaffNumber(String staffNumber);
    boolean existsByEmail(String email);
    boolean existsByEmailAndIdNot(String email, Long id);
    boolean existsByStaffNumberAndIdNot(String staffNumber, Long id);
    Optional<Teacher> findByUserUsername(String username);
    Optional<Teacher> findByUserId(Long userId);
}
