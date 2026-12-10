package com.tezzar.notifications.client;

import com.tezzar.notifications.client.dto.ApiResponse;
import com.tezzar.notifications.client.dto.CustomerNotificationContact;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "security-service", path = "/security/internal/customer-profiles",
        url = "${security.client.url:}", configuration = com.tezzar.notifications.config.InternalServiceFeignConfig.class)
public interface SecurityCustomerProfileClient {

    @GetMapping("/{id}/notification-contact")
    ApiResponse<CustomerNotificationContact> getNotificationContact(@PathVariable("id") String id);
}
