package com.tezzar.mkopo.light.loan.repayment;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ProviderPaymentRepository extends JpaRepository<ProviderPayment, String> {
    boolean existsByProviderReference(String providerReference);
}
