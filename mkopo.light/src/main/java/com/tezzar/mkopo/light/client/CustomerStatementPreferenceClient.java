package com.tezzar.mkopo.light.client;

import com.tezzar.mkopo.light.client.dto.ClientApiResponse;
import com.tezzar.mkopo.light.client.dto.CustomerStatementNotificationContact;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "security-service", contextId = "customerStatementPreferenceClient")
public interface CustomerStatementPreferenceClient {
    @GetMapping("/security/customer-profiles/{id}/notification-contact")
    ClientApiResponse<CustomerStatementNotificationContact> getNotificationContact(@PathVariable String id);
}
