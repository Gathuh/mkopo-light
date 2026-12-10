package com.tezzar.mkopo.light.loan.account.response;

import com.tezzar.mkopo.light.loan.account.Disbursement;
import com.tezzar.mkopo.light.loan.account.DisbursementProvider;
import com.tezzar.mkopo.light.loan.account.DisbursementStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record DisbursementResponse(
        String id,
        String applicationId,
        String loanAccountId,
        BigDecimal amount,
        DisbursementProvider provider,
        String destinationReference,
        String providerReference,
        DisbursementStatus status,
        String disbursedByUserId,
        LocalDateTime requestedAt,
        LocalDateTime completedAt,
        String failureReason
) {
    public static DisbursementResponse fromEntity(Disbursement disbursement) {
        return new DisbursementResponse(
                disbursement.getId(),
                disbursement.getApplicationId(),
                disbursement.getLoanAccountId(),
                disbursement.getAmount(),
                disbursement.getProvider(),
                disbursement.getDestinationReference(),
                disbursement.getProviderReference(),
                disbursement.getStatus(),
                disbursement.getDisbursedByUserId(),
                disbursement.getRequestedAt(),
                disbursement.getCompletedAt(),
                disbursement.getFailureReason()
        );
    }
}
