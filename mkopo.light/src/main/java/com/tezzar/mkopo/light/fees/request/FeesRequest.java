package com.tezzar.mkopo.light.fees.request;

import com.tezzar.mkopo.light.fees.FeeEntity;
import com.tezzar.mkopo.light.fees.enums.CalculationType;
import com.tezzar.mkopo.light.fees.enums.FeeRecurrence;
import com.tezzar.mkopo.light.fees.enums.FeeTiming;
import com.tezzar.mkopo.light.fees.enums.FeeType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record FeesRequest(
        @NotNull(message = "Fee type cannot be null")
        FeeType feeType,

        @NotNull(message = "Calculation type cannot be null")
        CalculationType calculationType,

        BigDecimal value,

        @NotNull(message = "Fee timing cannot be null")
        FeeTiming timing,

        @Min(value = 0, message = "Trigger days cannot be negative")
        Integer triggerDays,

        FeeRecurrence recurrence
) {
    public static FeeEntity fromRequestToEntity(FeesRequest request) {
        return FeeEntity.builder()
                .feeType(request.feeType())
                .calculationType(request.calculationType())
                .value(request.value())
                .timing(request.timing())
                .triggerDays(request.triggerDays())
                .recurrence(request.recurrence())
                .build();
    }
}
