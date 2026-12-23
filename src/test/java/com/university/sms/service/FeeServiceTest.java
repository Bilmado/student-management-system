package com.university.sms.service;

import com.university.sms.dto.PaymentRequest;
import com.university.sms.exception.BadRequestException;
import com.university.sms.model.Fee;
import com.university.sms.model.FeeStatus;
import com.university.sms.model.PaymentMethod;
import com.university.sms.repository.FeeRepository;
import com.university.sms.repository.PaymentRepository;
import com.university.sms.repository.StudentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static com.university.sms.service.TestData.student;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FeeServiceTest {

    @Mock FeeRepository feeRepository;
    @Mock PaymentRepository paymentRepository;
    @Mock StudentRepository studentRepository;
    @InjectMocks FeeService service;
    Fee fee;

    @BeforeEach
    void setUp() {
        fee = new Fee();
        fee.setId(1L);
        fee.setStudent(student(1, "Ann", "Lee"));
        fee.setDescription("Tuition");
        fee.setAmount(new BigDecimal("1000.00"));
        fee.setDueDate(LocalDate.now().plusDays(5));
    }

    @Test
    void partialThenFullPaymentUpdatesStatus() {
        when(feeRepository.findById(1L)).thenReturn(Optional.of(fee));
        when(paymentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.recordPayment(1L, new PaymentRequest(new BigDecimal("400"), null, PaymentMethod.CASH, null));
        assertThat(fee.getStatus()).isEqualTo(FeeStatus.PARTIALLY_PAID);
        assertThat(fee.getBalance()).isEqualByComparingTo("600");

        service.recordPayment(1L, new PaymentRequest(new BigDecimal("600"), null, PaymentMethod.CARD, "R1"));
        assertThat(fee.getStatus()).isEqualTo(FeeStatus.PAID);
        assertThat(fee.getBalance()).isEqualByComparingTo("0");
    }

    @Test
    void rejectsOverpayment() {
        when(feeRepository.findById(1L)).thenReturn(Optional.of(fee));
        assertThatThrownBy(() -> service.recordPayment(1L,
                new PaymentRequest(new BigDecimal("1000.01"), null, PaymentMethod.CASH, null)))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("exceeds");
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void summaryAddsUpAndCountsOverdue() {
        Fee overdue = new Fee();
        overdue.setStudent(fee.getStudent());
        overdue.setAmount(new BigDecimal("500"));
        overdue.setDueDate(LocalDate.now().minusDays(1));
        fee.setAmountPaid(new BigDecimal("1000"));
        fee.setStatus(FeeStatus.PAID);
        when(feeRepository.findAll()).thenReturn(List.of(fee, overdue));

        var s = service.summary();
        assertThat(s.totalBilled()).isEqualByComparingTo("1500");
        assertThat(s.totalCollected()).isEqualByComparingTo("1000");
        assertThat(s.totalOutstanding()).isEqualByComparingTo("500");
        assertThat(s.overdueCount()).isEqualTo(1);
        assertThat(s.paidCount()).isEqualTo(1);
    }

    @Test
    void statusRules() {
        assertThat(FeeService.statusFor(BigDecimal.TEN, BigDecimal.ZERO)).isEqualTo(FeeStatus.UNPAID);
        assertThat(FeeService.statusFor(BigDecimal.TEN, BigDecimal.ONE)).isEqualTo(FeeStatus.PARTIALLY_PAID);
        assertThat(FeeService.statusFor(BigDecimal.TEN, BigDecimal.TEN)).isEqualTo(FeeStatus.PAID);
    }
}
