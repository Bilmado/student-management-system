package com.university.sms.dto;

import java.math.BigDecimal;

public record FeeSummary(BigDecimal totalBilled, BigDecimal totalCollected, BigDecimal totalOutstanding,
                         long paidCount, long partiallyPaidCount, long unpaidCount, long overdueCount) {
}
