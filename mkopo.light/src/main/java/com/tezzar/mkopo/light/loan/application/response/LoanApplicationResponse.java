package com.tezzar.mkopo.light.loan.application.response;

import com.tezzar.mkopo.light.loan.application.LoanApplication;
import com.tezzar.mkopo.light.loan.application.LoanApplicationStatus;
import com.tezzar.mkopo.light.loan.pricing.BillingType;
import com.tezzar.mkopo.light.tenure.enums.RepaymentStructure;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record LoanApplicationResponse(
        String id,
        String applicationNumber,
        LoanApplicationStatus status,
        String customerId,
        String customerNumber,
        String customerKycStatus,
        String customerSegment,
        String customerRiskGrade,
        String productId,
        String productName,
        String tenureId,
        BigDecimal requestedPrincipal,
        BigDecimal reservedAmount,
        BigDecimal effectiveMinimumAmount,
        BigDecimal effectiveMaximumAmount,
        BillingType billingType,
        Integer consolidatedDueDay,
        Boolean capitalized,
        BigDecimal upfrontFeeTotal,
        BigDecimal capitalizedFeeTotal,
        BigDecimal deferredFeeTotal,
        BigDecimal netDisbursement,
        BigDecimal totalRepayable,
        RepaymentStructure repaymentStructure,
        LocalDate pricingDate,
        LocalDate contractualMaturityDate,
        LocalDate maturityDate,
        LocalDateTime submittedAt,
        LocalDateTime approvedAt,
        String approvedByUserId,
        LocalDateTime disbursedAt,
        String loanAccountId,
        LocalDateTime rejectedAt,
        String rejectedByUserId,
        String rejectionReason,
        LocalDateTime cancelledAt,
        String cancelledByUserId,
        String cancellationReason,
        Long version,
        List<LoanApplicationFeeSnapshotResponse> feeSnapshots,
        List<LoanApplicationInstallmentSnapshotResponse> installmentSnapshots
) {
    public static LoanApplicationResponse fromEntity(LoanApplication application) {
        return new LoanApplicationResponse(
                application.getId(),
                application.getApplicationNumber(),
                application.getStatus(),
                application.getCustomerId(),
                application.getCustomerNumber(),
                application.getCustomerKycStatus(),
                application.getCustomerSegment(),
                application.getCustomerRiskGrade(),
                application.getProductId(),
                application.getProductName(),
                application.getTenureId(),
                application.getRequestedPrincipal(),
                application.getReservedAmount(),
                application.getEffectiveMinimumAmount(),
                application.getEffectiveMaximumAmount(),
                application.getBillingType(),
                application.getConsolidatedDueDay(),
                application.getCapitalized(),
                application.getUpfrontFeeTotal(),
                application.getCapitalizedFeeTotal(),
                application.getDeferredFeeTotal(),
                application.getNetDisbursement(),
                application.getTotalRepayable(),
                application.getRepaymentStructure(),
                application.getPricingDate(),
                application.getContractualMaturityDate(),
                application.getMaturityDate(),
                application.getSubmittedAt(),
                application.getApprovedAt(),
                application.getApprovedByUserId(),
                application.getDisbursedAt(),
                application.getLoanAccountId(),
                application.getRejectedAt(),
                application.getRejectedByUserId(),
                application.getRejectionReason(),
                application.getCancelledAt(),
                application.getCancelledByUserId(),
                application.getCancellationReason(),
                application.getVersion(),
                application.getFeeSnapshots().stream()
                        .map(LoanApplicationFeeSnapshotResponse::fromEntity)
                        .toList(),
                application.getInstallmentSnapshots().stream()
                        .map(LoanApplicationInstallmentSnapshotResponse::fromEntity)
                        .toList()
        );
    }
}
