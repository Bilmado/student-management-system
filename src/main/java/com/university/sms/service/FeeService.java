package com.university.sms.service;

import com.university.sms.dto.*;
import com.university.sms.exception.BadRequestException;
import com.university.sms.exception.ResourceNotFoundException;
import com.university.sms.model.*;
import com.university.sms.repository.FeeRepository;
import com.university.sms.repository.PaymentRepository;
import com.university.sms.repository.StudentRepository;
import com.university.sms.security.SecurityUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
public class FeeService {

    private final FeeRepository feeRepository;
    private final PaymentRepository paymentRepository;
    private final StudentRepository studentRepository;

    public FeeService(FeeRepository feeRepository, PaymentRepository paymentRepository,
                      StudentRepository studentRepository) {
        this.feeRepository = feeRepository;
        this.paymentRepository = paymentRepository;
        this.studentRepository = studentRepository;
    }

    public FeeResponse create(FeeRequest req) {
        Student s = studentRepository.findById(req.studentId())
                .orElseThrow(() -> new ResourceNotFoundException("Student", req.studentId()));
        Fee f = new Fee();
        f.setStudent(s);
        f.setDescription(req.description().trim());
        f.setAmount(req.amount());
        f.setDueDate(req.dueDate());
        return FeeResponse.from(feeRepository.save(f));
    }

    public FeeResponse update(Long id, FeeRequest req) {
        Fee f = findEntity(id);
        if (req.amount().compareTo(f.getAmountPaid()) < 0) {
            throw new BadRequestException("Amount cannot be lower than what has already been paid (" + f.getAmountPaid() + ")");
        }
        f.setDescription(req.description().trim());
        f.setAmount(req.amount());
        f.setDueDate(req.dueDate());
        f.setStatus(statusFor(f.getAmount(), f.getAmountPaid()));
        return FeeResponse.from(f);
    }

    public void delete(Long id) {
        feeRepository.delete(findEntity(id));
    }

    @Transactional(readOnly = true)
    public FeeResponse get(Long id) {
        return FeeResponse.from(findEntity(id));
    }

    @Transactional(readOnly = true)
    public Fee findEntity(Long id) {
        return feeRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Fee", id));
    }

    @Transactional(readOnly = true)
    public PageResponse<FeeResponse> search(Long studentId, FeeStatus status, Pageable pageable) {
        Page<Fee> page;
        if (studentId != null && status != null) page = feeRepository.findByStudentIdAndStatus(studentId, status, pageable);
        else if (studentId != null) page = feeRepository.findByStudentId(studentId, pageable);
        else if (status != null) page = feeRepository.findByStatus(status, pageable);
        else page = feeRepository.findAll(pageable);
        return PageResponse.of(page, FeeResponse::from);
    }

    @Transactional(readOnly = true)
    public List<FeeResponse> byStudent(Long studentId) {
        if (!studentRepository.existsById(studentId)) throw new ResourceNotFoundException("Student", studentId);
        return feeRepository.findByStudentId(studentId).stream().map(FeeResponse::from).toList();
    }

    /** Records a payment against a fee and updates its status (UNPAID / PARTIALLY_PAID / PAID). */
    public PaymentResponse recordPayment(Long feeId, PaymentRequest req) {
        Fee fee = findEntity(feeId);
        if (fee.getStatus() == FeeStatus.PAID) throw new BadRequestException("This fee is already fully paid");
        if (req.amount().compareTo(fee.getBalance()) > 0) {
            throw new BadRequestException("Payment of " + req.amount() + " exceeds the outstanding balance of "
                    + fee.getBalance());
        }
        Payment p = new Payment();
        p.setFee(fee);
        p.setAmount(req.amount());
        p.setPaymentDate(req.paymentDate() == null ? LocalDate.now() : req.paymentDate());
        p.setMethod(req.method());
        p.setReference(req.reference());
        p.setRecordedBy(SecurityUtils.currentUsername());
        fee.setAmountPaid(fee.getAmountPaid().add(req.amount()));
        fee.setStatus(statusFor(fee.getAmount(), fee.getAmountPaid()));
        return PaymentResponse.from(paymentRepository.save(p));
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> payments(Long feeId) {
        findEntity(feeId);
        return paymentRepository.findByFeeIdOrderByPaymentDateAsc(feeId).stream().map(PaymentResponse::from).toList();
    }

    /** Every payment made for one student, newest first. */
    @Transactional(readOnly = true)
    public List<PaymentResponse> paymentsByStudent(Long studentId) {
        if (!studentRepository.existsById(studentId)) throw new ResourceNotFoundException("Student", studentId);
        return paymentRepository.findByFeeStudentIdOrderByPaymentDateDesc(studentId).stream()
                .map(PaymentResponse::from).toList();
    }

    public static FeeStatus statusFor(BigDecimal amount, BigDecimal paid) {
        if (paid.signum() <= 0) return FeeStatus.UNPAID;
        return paid.compareTo(amount) >= 0 ? FeeStatus.PAID : FeeStatus.PARTIALLY_PAID;
    }

    @Transactional(readOnly = true)
    public FeeSummary summary() {
        List<Fee> fees = feeRepository.findAll();
        BigDecimal billed = fees.stream().map(Fee::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal collected = fees.stream().map(Fee::getAmountPaid).reduce(BigDecimal.ZERO, BigDecimal::add);
        LocalDate today = LocalDate.now();
        return new FeeSummary(billed, collected, billed.subtract(collected),
                fees.stream().filter(f -> f.getStatus() == FeeStatus.PAID).count(),
                fees.stream().filter(f -> f.getStatus() == FeeStatus.PARTIALLY_PAID).count(),
                fees.stream().filter(f -> f.getStatus() == FeeStatus.UNPAID).count(),
                fees.stream().filter(f -> f.getStatus() != FeeStatus.PAID && f.getDueDate().isBefore(today)).count());
    }
}
