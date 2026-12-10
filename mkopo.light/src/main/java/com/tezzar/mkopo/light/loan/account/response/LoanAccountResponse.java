package com.tezzar.mkopo.light.loan.account.response;

import com.tezzar.mkopo.light.loan.account.LoanAccount;
import com.tezzar.mkopo.light.loan.account.LoanAccountStatus;
import com.tezzar.mkopo.light.loan.pricing.BillingType;
import com.tezzar.mkopo.light.tenure.enums.RepaymentStructure;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record LoanAccountResponse(
        String id,
        String accountNumber,
        String applicationId,
        String customerId,
        String customerNumber,
        String productId,
        String productName,
        String tenureId,
        BigDecimal principalAmount,
        BigDecimal netDisbursement,
        BigDecimal totalRepayable,
        BigDecimal outstandingBalance,
        BigDecimal totalRepaid,
        BillingType billingType,
        Integer consolidatedDueDay,
        RepaymentStructure repaymentStructure,
        LocalDate contractualMaturityDate,
        LocalDate maturityDate,
        LoanAccountStatus status,
        LocalDateTime disbursedAt,
        String disbursedByUserId,
        Long version,
        List<LoanAccountInstallmentResponse> installments,
        DisbursementResponse disbursement
) {
    public static LoanAccountResponse fromEntity(
            LoanAccount account,
            DisbursementResponse disbursement) {
        return new LoanAccountResponse(
                account.getId(),
                account.getAccountNumber(),
                account.getApplicationId(),
                account.getCustomerId(),
                account.getCustomerNumber(),
                account.getProductId(),
                account.getProductName(),
                account.getTenureId(),
                account.getPrincipalAmount(),
                account.getNetDisbursement(),
                account.getTotalRepayable(),
                account.getOutstandingBalance(),
                account.getTotalRepaid(),
                account.getBillingType(),
                account.getConsolidatedDueDay(),
                account.getRepaymentStructure(),
                account.getContractualMaturityDate(),
                account.getMaturityDate(),
                account.getStatus(),
                account.getDisbursedAt(),
                account.getDisbursedByUserId(),
                account.getVersion(),
                account.getInstallments().stream()
                        .map(LoanAccountInstallmentResponse::fromEntity)
                        .toList(),
                disbursement
        );
    }
}
