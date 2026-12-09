package com.tezzar.mkopo.light.client;

import com.tezzar.mkopo.light.client.dto.ClientApiResponse;
import com.tezzar.mkopo.light.client.dto.CustomerProfileClientResponse;
import com.tezzar.mkopo.light.exception.ServiceUnavailableException;
import org.springframework.stereotype.Component;

@Component
public class CustomerProfileClientFallback implements CustomerProfileClient {

    @Override
    public ClientApiResponse<CustomerProfileClientResponse> getProfileByUserId(String userId) {
        throw new ServiceUnavailableException(
                "Security service",
                "Cannot retrieve customer profile for user: " + userId);
    }

    @Override
    public ClientApiResponse<CustomerProfileClientResponse> getProfile(String id) {
        throw new ServiceUnavailableException(
                "Security service",
                "Cannot retrieve customer profile for user: " +id);
    }
}
