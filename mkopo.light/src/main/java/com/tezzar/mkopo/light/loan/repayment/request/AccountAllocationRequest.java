package com.tezzar.mkopo.light.loan.repayment.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record AccountAllocationRequest(
        @NotBlank(message = "Loan account ID cannot be blank") String loanAccountId,
        @NotNull(message = "Allocation amount cannot be null")
        @DecimalMin(value = "0.0001", message = "Allocation amount must be greater than zero")
        BigDecimal amount) {
}
