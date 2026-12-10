package com.tezzar.security.customer.response;

import java.util.List;

/** Minimal internal contact view for notification delivery. */
public record CustomerNotificationContactResponse(
        String customerProfileId,
        String userId,
        String customerSegment,
        String email,
        String phoneNumber,
        boolean emailNotificationsEnabled,
        boolean smsNotificationsEnabled,
        boolean pushNotificationsEnabled,
        String preferredNotificationChannel,
        boolean consolidatedStatementNotificationsEnabled,
        Integer statementNotificationDay,
        String statementNotificationChannel,
        List<String> deviceTokens) {
}
