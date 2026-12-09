package com.tezzar.mkopo.light.fees.response;

import com.tezzar.mkopo.light.fees.FeeEntity;
import com.tezzar.mkopo.light.fees.enums.CalculationType;
import com.tezzar.mkopo.light.fees.enums.FeeTiming;
import com.tezzar.mkopo.light.fees.enums.FeeStatus;
import com.tezzar.mkopo.light.fees.enums.FeeType;
import org.springframework.cglib.core.Local;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record FeeResponse(
        String id,
        FeeType feeType,
        CalculationType calculationType,
        BigDecimal value,
        FeeTiming timing,
        Integer triggerDays,
        FeeStatus status,
        LocalDateTime createdAt,
        LocalDateTime lastUpdatedAt,
        String createdBy,
        String lastUpdatedBy
) {
        public static FeeResponse fromEntity(FeeEntity fee) {
                return new FeeResponse(
                        fee.getId(),
                        fee.getFeeType(),
                        fee.getCalculationType(),
                        fee.getValue(),
                        fee.getTiming(),
                        fee.getTriggerDays(),
                        fee.getStatus(),
                        fee.getCreatedAt(),
                        fee.getLastUpdatedAt(),
                        fee.getCreatedBy(),
                        fee.getLastUpdatedBy()
                );
        }
}
