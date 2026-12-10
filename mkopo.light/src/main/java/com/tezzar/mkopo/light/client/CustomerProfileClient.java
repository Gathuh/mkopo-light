package com.tezzar.mkopo.light.client;

import com.tezzar.mkopo.light.client.dto.ClientApiResponse;
import com.tezzar.mkopo.light.client.dto.CustomerProfileClientResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(
        name = "security-service",
        contextId = "customerProfileClient",
        fallback = CustomerProfileClientFallback.class,
        configuration = com.tezzar.mkopo.light.config.InternalServiceFeignConfig.class
)
public interface CustomerProfileClient {

    @GetMapping("/security/internal/customer-profiles/user/{userId}")
    ClientApiResponse<CustomerProfileClientResponse> getProfileByUserId(
            @PathVariable String userId);


    @GetMapping("/security/internal/customer-profiles/{id}")
    ClientApiResponse<CustomerProfileClientResponse>getProfile(@PathVariable String id);
}
