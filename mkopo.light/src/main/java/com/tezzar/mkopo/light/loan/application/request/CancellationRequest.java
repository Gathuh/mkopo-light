package com.tezzar.mkopo.light.loan.application.request;

import jakarta.validation.constraints.NotBlank;

public record CancellationRequest(
        @NotBlank(message = "Cancelling user ID cannot be blank")
        String cancelledByUserId,

        @NotBlank(message = "Cancellation reason cannot be blank")
        String cancellationReason
) {
}
