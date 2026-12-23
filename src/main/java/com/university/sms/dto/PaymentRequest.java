package com.university.sms.dto;

import com.university.sms.model.PaymentMethod;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PaymentRequest(
        @NotNull(message = "Amount is required") @DecimalMin(value = "0.01", message = "Amount must be greater than 0") BigDecimal amount,
        @PastOrPresent(message = "Payment date cannot be in the future") LocalDate paymentDate,
        @NotNull(message = "method is required (CASH, CARD, BANK_TRANSFER or MOBILE_MONEY)") PaymentMethod method,
        @Size(max = 60) String reference) {
}
