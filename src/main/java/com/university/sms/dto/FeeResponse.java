package com.university.sms.dto;

import com.university.sms.model.Fee;
import com.university.sms.model.FeeStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

public record FeeResponse(Long id, Long studentId, String studentName, String description, BigDecimal amount,
                          BigDecimal amountPaid, BigDecimal balance, LocalDate dueDate, FeeStatus status,
                          boolean overdue) {

    public static FeeResponse from(Fee f) {
        boolean overdue = f.getStatus() != FeeStatus.PAID && f.getDueDate().isBefore(LocalDate.now());
        return new FeeResponse(f.getId(), f.getStudent().getId(), f.getStudent().getFullName(), f.getDescription(),
                f.getAmount(), f.getAmountPaid(), f.getBalance(), f.getDueDate(), f.getStatus(), overdue);
    }
}
