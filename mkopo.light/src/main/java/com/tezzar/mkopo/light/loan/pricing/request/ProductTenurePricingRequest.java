package com.tezzar.mkopo.light.loan.pricing.request;

import com.tezzar.mkopo.light.loan.pricing.BillingType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ProductTenurePricingRequest(
        @NotBlank(message = "Product ID cannot be blank")
        String productId,

        @NotBlank(message = "Tenure ID cannot be blank")
        String tenureId,

        @NotNull(message = "Requested principal cannot be null")
        @DecimalMin(value = "0.01", message = "Requested principal must be greater than zero")
        BigDecimal requestedPrincipal,

        @NotNull(message = "Pricing date cannot be null")
        LocalDate pricingDate,

        @NotNull(message = "Billing type cannot be null")
        BillingType billingType,

        @Min(value = 1, message = "Consolidated due day must be at least 1")
        @Max(value = 31, message = "Consolidated due day must not exceed 31")
        Integer consolidatedDueDay
) {
}
