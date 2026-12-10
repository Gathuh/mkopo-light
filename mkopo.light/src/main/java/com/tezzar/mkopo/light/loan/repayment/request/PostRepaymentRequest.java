package com.tezzar.mkopo.light.loan.repayment.request;

import com.tezzar.mkopo.light.loan.repayment.enums.PaymentProvider;
import com.tezzar.mkopo.light.loan.repayment.enums.RepaymentChannel;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * A request is either an individual payment (loanAccountId) or a consolidated payment
 * (customerId and accountAllocations). The service enforces that exactly one mode is used.
 */
public record PostRepaymentRequest(
        String loanAccountId,
        String customerId,
        @Valid List<AccountAllocationRequest> accountAllocations,
        @NotNull(message = "Payment amount cannot be null")
        @DecimalMin(value = "0.0001", message = "Payment amount must be greater than zero") BigDecimal amount,
        @NotNull(message = "Repayment channel cannot be null") RepaymentChannel channel,
        @NotNull(message = "Payment provider cannot be null") PaymentProvider provider,
        @NotBlank(message = "Provider reference cannot be blank") String providerReference,
        @NotNull(message = "Payment date cannot be null")
        @PastOrPresent(message = "Payment date cannot be in the future") LocalDateTime paidAt,
        String receivedByUserId) {
}
