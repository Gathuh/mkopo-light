package com.tezzar.security.customer;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CustomerDeviceTokenRepository extends JpaRepository<CustomerDeviceToken, String> {
    Optional<CustomerDeviceToken> findByToken(String token);
    Optional<CustomerDeviceToken> findByIdAndCustomerProfileId(String id, String customerProfileId);
    List<CustomerDeviceToken> findByCustomerProfileIdAndActiveTrue(String customerProfileId);
}
