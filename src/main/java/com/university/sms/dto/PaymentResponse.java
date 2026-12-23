package com.university.sms.dto;

import com.university.sms.model.Payment;
import com.university.sms.model.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PaymentResponse(Long id, Long feeId, BigDecimal amount, LocalDate paymentDate, PaymentMethod method,
                              String reference, String recordedBy) {

    public static PaymentResponse from(Payment p) {
        return new PaymentResponse(p.getId(), p.getFee().getId(), p.getAmount(), p.getPaymentDate(), p.getMethod(),
                p.getReference(), p.getRecordedBy());
    }
}
