package com.tezzar.mkopo.light.loan.pricing.response;

import com.tezzar.mkopo.light.fees.enums.CalculationType;
import com.tezzar.mkopo.light.fees.enums.FeeRecurrence;
import com.tezzar.mkopo.light.fees.enums.FeeTiming;
import com.tezzar.mkopo.light.fees.enums.FeeType;
import com.tezzar.mkopo.light.jointables.enums.FeeResolutionMode;

import java.math.BigDecimal;

public record ResolvedFeeResponse(
        String feeId,
        FeeType feeType,
        CalculationType calculationType,
        FeeTiming timing,
        BigDecimal configuredValue,
        BigDecimal calculatedAmount,
        Integer triggerDays,
        FeeRecurrence recurrence,
        boolean capitalized,
        boolean contingent,
        boolean includedInTotalRepayable,
        String source,
        FeeResolutionMode resolutionMode
) {
}
