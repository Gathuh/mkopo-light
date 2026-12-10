package com.tezzar.mkopo.light.loan.account.response;

import com.tezzar.mkopo.light.loan.account.AccountChargeStatus;
import com.tezzar.mkopo.light.loan.account.AccountChargeType;
import com.tezzar.mkopo.light.loan.account.LoanAccountCharge;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record LoanAccountChargeResponse(
        String id,
        String sourceFeeId,
        String installmentId,
        AccountChargeType chargeType,
        LocalDate chargeDate,
        LocalDate dueDate,
        BigDecimal amount,
        BigDecimal paidAmount,
        BigDecimal outstandingAmount,
        AccountChargeStatus status,
        String idempotencyKey,
        LocalDateTime paidAt
) {
    public static LoanAccountChargeResponse fromEntity(LoanAccountCharge charge) {
        return new LoanAccountChargeResponse(
                charge.getId(),
                charge.getFeeSnapshot().getSourceFeeId(),
                charge.getInstallmentId(),
                charge.getChargeType(),
                charge.getChargeDate(),
                charge.getDueDate(),
                charge.getAmount(),
                charge.getPaidAmount(),
                charge.getOutstandingAmount(),
                charge.getStatus(),
                charge.getIdempotencyKey(),
                charge.getPaidAt()
        );
    }
}
