package com.tezzar.mkopo.light.limit.request;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

public record UpdateLoanLimitRequest(
        @JsonAlias("maxAmount")
        @NotNull(message = "Approved limit cannot be null")
        @DecimalMin(value = "1.00", message = "Approved limit must be greater than zero")
        BigDecimal approvedLimit,

        @PositiveOrZero(message = "Version cannot be negative")
        Long version,

        String notes
) {
}
