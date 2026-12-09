package com.tezzar.mkopo.light.tenure.response;

import com.tezzar.mkopo.light.fees.response.FeeResponse;
import com.tezzar.mkopo.light.jointables.TenureFee;
import com.tezzar.mkopo.light.jointables.enums.FeeResolutionMode;

import java.time.LocalDateTime;

public record TenureFeeResponse(
        String feeId,
        FeeResponse fee,
        FeeResolutionMode feeResolutionMode,
        LocalDateTime attachedAt
) {
    public static TenureFeeResponse fromEntity(TenureFee tenureFee) {
        return new TenureFeeResponse(
                tenureFee.getFee().getId(),
                FeeResponse.fromEntity(tenureFee.getFee()),
                tenureFee.getFeeResolutionMode(),
                tenureFee.getAttachedAt()
        );
    }
}
