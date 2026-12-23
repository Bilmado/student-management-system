package com.university.sms.repository;

import com.university.sms.model.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByFeeIdOrderByPaymentDateAsc(Long feeId);
    List<Payment> findByFeeStudentIdOrderByPaymentDateDesc(Long studentId);
}
