package com.tezzar.mkopo.light.loan.repayment.response;

import com.tezzar.mkopo.light.loan.account.LoanAccountStatus;
import com.tezzar.mkopo.light.loan.repayment.enums.PaymentProvider;
import com.tezzar.mkopo.light.loan.repayment.Repayment;
import com.tezzar.mkopo.light.loan.repayment.enums.RepaymentChannel;
import com.tezzar.mkopo.light.loan.repayment.enums.RepaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record RepaymentResponse(
        String id,
        String loanAccountId,
        BigDecimal amount,
        RepaymentChannel channel,
        PaymentProvider provider,
        String providerReference,
        String receivedByUserId,
        LocalDateTime paidAt,
        LocalDateTime recordedAt,
        RepaymentStatus status,
        BigDecimal feeAmountApplied,
        BigDecimal chargeAmountApplied,
        BigDecimal principalAmountApplied,
        BigDecimal balanceAfterPayment,
        LoanAccountStatus accountStatusAfterPayment,
        List<RepaymentAllocationResponse> allocations
) {
    public static RepaymentResponse fromEntity(Repayment repayment) {
        return new RepaymentResponse(
                repayment.getId(),
                repayment.getLoanAccountId(),
                repayment.getAmount(),
                repayment.getChannel(),
                repayment.getProvider(),
                repayment.getProviderReference(),
                repayment.getReceivedByUserId(),
                repayment.getPaidAt(),
                repayment.getRecordedAt(),
                repayment.getStatus(),
                repayment.getFeeAmountApplied(),
                repayment.getChargeAmountApplied(),
                repayment.getPrincipalAmountApplied(),
                repayment.getBalanceAfterPayment(),
                repayment.getAccountStatusAfterPayment(),
                repayment.getAllocations().stream()
                        .map(RepaymentAllocationResponse::fromEntity)
                        .toList()
        );
    }
}
