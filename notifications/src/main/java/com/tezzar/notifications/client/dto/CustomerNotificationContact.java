package com.tezzar.notifications.client.dto;

import java.util.List;

public record CustomerNotificationContact(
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
