package com.tezzar.mkopo.light.limit.request;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CreateLoanLimitRequest(
        @NotBlank(message = "Customer ID cannot be blank")
        String customerId,

        @JsonAlias("maxAmount")
        @NotNull(message = "Approved limit cannot be null")
        @DecimalMin(value = "1.00", message = "Approved limit must be greater than zero")
        BigDecimal approvedLimit,

        String notes
) {
}
