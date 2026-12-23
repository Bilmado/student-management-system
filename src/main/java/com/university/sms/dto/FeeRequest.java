package com.university.sms.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record FeeRequest(
        @NotNull(message = "studentId is required") Long studentId,
        @NotBlank(message = "Description is required") @Size(max = 120) String description,
        @NotNull(message = "Amount is required") @DecimalMin(value = "0.01", message = "Amount must be greater than 0") BigDecimal amount,
        @NotNull(message = "dueDate is required (yyyy-MM-dd)") LocalDate dueDate) {
}
