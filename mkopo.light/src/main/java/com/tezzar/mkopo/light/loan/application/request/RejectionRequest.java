package com.tezzar.mkopo.light.loan.application.request;

import jakarta.validation.constraints.NotBlank;

public record RejectionRequest(
        @NotBlank(message = "Rejecting user ID cannot be blank")
        String rejectedByUserId,

        @NotBlank(message = "Rejection reason cannot be blank")
        String rejectionReason
) {
}
