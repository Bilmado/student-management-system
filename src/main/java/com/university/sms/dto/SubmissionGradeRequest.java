package com.university.sms.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SubmissionGradeRequest(
        @NotNull(message = "marks are required") @DecimalMin(value = "0.0", message = "marks cannot be negative") Double marks,
        @Size(max = 1000) String feedback) {
}
