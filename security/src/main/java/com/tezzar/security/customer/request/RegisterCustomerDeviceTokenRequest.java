package com.tezzar.security.customer.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterCustomerDeviceTokenRequest(
        @NotBlank(message = "Device token cannot be blank")
        @Size(max = 512, message = "Device token must not exceed 512 characters")
        String token,

        @NotBlank(message = "Device platform cannot be blank")
        @Size(max = 32, message = "Device platform must not exceed 32 characters")
        String platform) {
}
