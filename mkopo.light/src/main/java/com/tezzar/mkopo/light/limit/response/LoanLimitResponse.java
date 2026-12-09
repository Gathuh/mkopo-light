package com.tezzar.mkopo.light.limit.response;

import com.tezzar.mkopo.light.limit.LoanLimit;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record LoanLimitResponse(
        String id,
        String customerId,
        BigDecimal approvedLimit,
        BigDecimal reservedExposure,
        BigDecimal utilizedExposure,
        BigDecimal availableLimit,
        Long version,
        String notes,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static LoanLimitResponse fromEntity(LoanLimit limit) {
        return new LoanLimitResponse(
                limit.getId(),
                limit.getCustomerId(),
                limit.getApprovedLimit(),
                limit.getReservedExposure(),
                limit.getUtilizedExposure(),
                limit.getAvailableLimit(),
                limit.getVersion(),
                limit.getNotes(),
                limit.getCreatedAt(),
                limit.getUpdatedAt()
        );
    }
}
