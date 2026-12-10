package com.tezzar.notifications.kafka;

import com.tezzar.notifications.domain.enums.LoanEventType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Optional;

@Component
public class LifecycleEventMapper {

    public Optional<LoanEventMessage> map(LifecycleEventEnvelope envelope) {
        if (envelope.schemaVersion() != 1) {
            throw new IllegalArgumentException("Unsupported loan event schemaVersion: " + envelope.schemaVersion());
        }

        LoanEventType eventType = mapEventType(envelope.eventType());
        if (eventType == null) {
            return Optional.empty();
        }

        Map<String, Object> payload = envelope.payload() == null ? Map.of() : envelope.payload();
        String loanId = value(payload, "loanAccountId", "applicationId");
        if (loanId == null && envelope.aggregate() != null) {
            loanId = envelope.aggregate().id();
        }
        String customerId = value(payload, "customerId");
        if (customerId == null || customerId.isBlank()) {
            throw new IllegalArgumentException("Loan event " + envelope.eventId() + " has no customerId payload field");
        }

        return Optional.of(new LoanEventMessage(
                eventType,
                loanId,
                customerId,
                value(payload, "productId"),
                value(payload, "productName"),
                decimal(payload, "principalAmount", "requestedPrincipal"),
                decimal(payload, "totalOutstanding", "outstandingBalance", "balanceAfterPayment", "outstandingAmount"),
                decimal(payload, "paymentAmount", "amount"),
                date(payload, "dueDate"),
                envelope.actor() == null ? null : envelope.actor().id(),
                occurredAt(envelope.occurredAt())));
    }

    private LoanEventType mapEventType(String eventType) {
        return switch (eventType) {
            case "loan.application.submitted" -> LoanEventType.LOAN_CREATED;
            case "loan.application.approved" -> LoanEventType.LOAN_APPROVED;
            case "loan.disbursed" -> LoanEventType.LOAN_DISBURSED;
            case "loan.application.cancelled" -> LoanEventType.LOAN_CANCELLED;
            case "loan.repayment.posted" -> LoanEventType.REPAYMENT_RECEIVED;
            case "loan.account.closed" -> LoanEventType.LOAN_CLOSED;
            case "loan.account.overdue" -> LoanEventType.LOAN_OVERDUE;
            case "loan.account.written-off" -> LoanEventType.LOAN_WRITTEN_OFF;
            case "loan.due-reminder" -> LoanEventType.DUE_REMINDER;
            case "loan.customer-statement.generated" -> LoanEventType.CUSTOMER_STATEMENT_GENERATED;
            default -> null;
        };
    }

    private String value(Map<String, Object> payload, String... keys) {
        for (String key : keys) {
            Object value = payload.get(key);
            if (value != null) {
                return String.valueOf(value);
            }
        }
        return null;
    }

    private BigDecimal decimal(Map<String, Object> payload, String... keys) {
        String value = value(payload, keys);
        return value == null || value.isBlank() ? null : new BigDecimal(value);
    }

    private LocalDate date(Map<String, Object> payload, String key) {
        String value = value(payload, key);
        return value == null || value.isBlank() ? null : LocalDate.parse(value);
    }

    private LocalDateTime occurredAt(Instant occurredAt) {
        return occurredAt == null ? LocalDateTime.now(ZoneOffset.UTC)
                : LocalDateTime.ofInstant(occurredAt, ZoneOffset.UTC);
    }
}
