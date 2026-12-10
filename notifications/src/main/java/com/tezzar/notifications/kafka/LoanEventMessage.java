package com.tezzar.notifications.kafka;

import com.tezzar.notifications.domain.enums.LoanEventType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Internal compatibility model used by existing notification templates and rules. */
public record LoanEventMessage(
        LoanEventType eventType,
        String loanId,
        String customerId,
        String productId,
        String productName,
        BigDecimal principalAmount,
        BigDecimal outstandingBalance,
        BigDecimal paymentAmount,
        LocalDate dueDate,
        String approvedByUserId,
        LocalDateTime occurredAt
) {
}
