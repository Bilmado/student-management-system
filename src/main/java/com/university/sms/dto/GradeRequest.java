package com.university.sms.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

public record GradeRequest(
        @NotNull(message = "Score is required")
        @DecimalMin(value = "0.0", message = "Score cannot be below 0")
        @DecimalMax(value = "100.0", message = "Score cannot be above 100") Double score) {
}
