package com.tezzar.mkopo.light.loan.application;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LoanApplicationRepository extends JpaRepository<LoanApplication, String> {
    List<LoanApplication> findByCustomerIdOrderBySubmittedAtDesc(String customerId);
}
