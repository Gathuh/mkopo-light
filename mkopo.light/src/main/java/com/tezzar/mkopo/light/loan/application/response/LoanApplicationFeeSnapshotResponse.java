package com.tezzar.mkopo.light.loan.application.response;

import com.tezzar.mkopo.light.fees.enums.CalculationType;
import com.tezzar.mkopo.light.fees.enums.FeeRecurrence;
import com.tezzar.mkopo.light.fees.enums.FeeTiming;
import com.tezzar.mkopo.light.fees.enums.FeeType;
import com.tezzar.mkopo.light.jointables.enums.FeeResolutionMode;
import com.tezzar.mkopo.light.loan.application.LoanApplicationFeeSnapshot;

import java.math.BigDecimal;

public record LoanApplicationFeeSnapshotResponse(
        String feeId,
        FeeType feeType,
        CalculationType calculationType,
        FeeTiming timing,
        BigDecimal configuredValue,
        BigDecimal calculatedAmount,
        Integer triggerDays,
        FeeRecurrence recurrence,
        Boolean capitalized,
        Boolean contingent,
        Boolean includedInTotalRepayable,
        String source,
        FeeResolutionMode resolutionMode
) {
    public static LoanApplicationFeeSnapshotResponse fromEntity(
            LoanApplicationFeeSnapshot snapshot) {
        return new LoanApplicationFeeSnapshotResponse(
                snapshot.getFeeId(),
                snapshot.getFeeType(),
                snapshot.getCalculationType(),
                snapshot.getTiming(),
                snapshot.getConfiguredValue(),
                snapshot.getCalculatedAmount(),
                snapshot.getTriggerDays(),
                snapshot.getRecurrence(),
                snapshot.getCapitalized(),
                snapshot.getContingent(),
                snapshot.getIncludedInTotalRepayable(),
                snapshot.getSource(),
                snapshot.getResolutionMode()
        );
    }
}
