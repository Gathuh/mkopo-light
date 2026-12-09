package com.tezzar.mkopo.light.client;

import com.tezzar.mkopo.light.client.dto.ClientApiResponse;
import com.tezzar.mkopo.light.client.dto.CustomerProfileClientResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(
        name = "security-service",
        contextId = "customerProfileClient",
        fallback = CustomerProfileClientFallback.class
)
public interface CustomerProfileClient {

    @GetMapping("/security/customer-profiles/user/{userId}")
    ClientApiResponse<CustomerProfileClientResponse> getProfileByUserId(
            @PathVariable String userId);


    @GetMapping("/security/customer-profiles/{id}")
    ClientApiResponse<CustomerProfileClientResponse>getProfile(@PathVariable String id);
}
