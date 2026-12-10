package com.tezzar.security.customer.response;

import com.tezzar.security.customer.CustomerDeviceToken;

import java.time.LocalDateTime;

public record CustomerDeviceTokenResponse(
        String id,
        String customerProfileId,
        String platform,
        boolean active,
        LocalDateTime lastSeenAt) {

    public static CustomerDeviceTokenResponse fromEntity(CustomerDeviceToken token) {
        return new CustomerDeviceTokenResponse(
                token.getId(), token.getCustomerProfileId(), token.getPlatform(),
                Boolean.TRUE.equals(token.getActive()), token.getLastSeenAt());
    }
}
