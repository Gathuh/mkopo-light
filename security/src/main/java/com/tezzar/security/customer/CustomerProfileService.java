package com.tezzar.security.customer;

import com.tezzar.security.customer.request.CreateCustomerProfileRequest;
import com.tezzar.security.customer.request.UpdateCustomerProfileRequest;
import com.tezzar.security.customer.response.CustomerProfileResponse;

import java.util.List;

public interface CustomerProfileService {
    CustomerProfileResponse createProfile(CreateCustomerProfileRequest request);
    CustomerProfileResponse findById(String id);
    CustomerProfileResponse findByUserId(String userId);
    List<CustomerProfileResponse> findAll();
    CustomerProfileResponse updateProfile(String id, UpdateCustomerProfileRequest request);
}
