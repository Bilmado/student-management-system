package com.university.sms.repository;

import com.university.sms.model.Fee;
import com.university.sms.model.FeeStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FeeRepository extends JpaRepository<Fee, Long> {
    List<Fee> findByStudentId(Long studentId);
    Page<Fee> findByStudentId(Long studentId, Pageable pageable);
    Page<Fee> findByStatus(FeeStatus status, Pageable pageable);
    Page<Fee> findByStudentIdAndStatus(Long studentId, FeeStatus status, Pageable pageable);
}
