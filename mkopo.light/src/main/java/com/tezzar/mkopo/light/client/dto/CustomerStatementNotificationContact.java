package com.tezzar.mkopo.light.client.dto;

public record CustomerStatementNotificationContact(
        String customerProfileId,
        boolean consolidatedStatementNotificationsEnabled,
        Integer statementNotificationDay,
        String statementNotificationChannel) {
}
