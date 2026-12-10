package com.tezzar.mkopo.light.client.dto;

public record CustomerProfileClientResponse(
        String id,
        String userId,
        String customerNumber,
        String kycStatus,
        String customerSegment,
        String riskGrade
) {
}
