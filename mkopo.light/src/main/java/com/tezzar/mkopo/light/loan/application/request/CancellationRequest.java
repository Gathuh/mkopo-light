package com.tezzar.mkopo.light.loan.application.request;

import jakarta.validation.constraints.NotBlank;

/** Cancellation actor is derived from the authenticated JWT subject. */
public record CancellationRequest(@NotBlank(message = "Cancellation reason cannot be blank") String cancellationReason) { }
