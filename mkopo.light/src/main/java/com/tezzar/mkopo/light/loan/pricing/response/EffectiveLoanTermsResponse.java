package com.tezzar.mkopo.light.loan.pricing.response;

import com.tezzar.mkopo.light.loan.pricing.BillingType;
import com.tezzar.mkopo.light.tenure.enums.RepaymentStructure;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record EffectiveLoanTermsResponse(
        String productId,
        String productName,
        String tenureId,
        BigDecimal requestedPrincipal,
        BigDecimal effectiveMinimumAmount,
        BigDecimal effectiveMaximumAmount,
        BillingType billingType,
        Integer consolidatedDueDay,
        boolean capitalized,
        List<ResolvedFeeResponse> resolvedFees,
        BigDecimal upfrontFeeTotal,
        BigDecimal capitalizedFeeTotal,
        BigDecimal deferredFeeTotal,
        BigDecimal netDisbursement,
        BigDecimal totalRepayable,
        RepaymentStructure repaymentStructure,
        LocalDate contractualMaturityDate,
        LocalDate maturityDate,
        List<PricingInstallmentResponse> installments
) {
}
