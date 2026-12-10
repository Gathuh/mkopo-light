package com.tezzar.security.customer.request;

import com.tezzar.security.customer.enums.PreferredNotificationChannel;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record UpdateStatementNotificationPreferenceRequest(
        @NotNull Boolean enabled,
        @Min(1) @Max(28) Integer notificationDay,
        PreferredNotificationChannel notificationChannel) {

    @AssertTrue(message = "notificationDay and notificationChannel are required when enabled is true")
    public boolean isCompleteWhenEnabled() {
        return !Boolean.TRUE.equals(enabled)
                || (notificationDay != null && notificationChannel != null);
    }
}
