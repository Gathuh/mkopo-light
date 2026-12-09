package com.tezzar.mkopo.light.loan.pricing.response;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PricingInstallmentResponse(
        int installmentNumber,
        LocalDate contractualDueDate,
        LocalDate dueDate,
        BigDecimal principalDue,
        BigDecimal feeDue,
        BigDecimal totalDue
) {
}
