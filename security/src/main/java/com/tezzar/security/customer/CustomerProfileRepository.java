package com.tezzar.security.customer;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CustomerProfileRepository extends JpaRepository<CustomerProfile, String> {
    Optional<CustomerProfile> findByUserId(String userId);
    boolean existsByUserId(String userId);
    boolean existsByNationalId(String nationalId);
}
