package com.tezzar.mkopo.light.loan.application.request;

import jakarta.validation.constraints.NotBlank;

/** Rejection actor is derived from the authenticated JWT subject. */
public record RejectionRequest(@NotBlank(message = "Rejection reason cannot be blank") String rejectionReason) { }
