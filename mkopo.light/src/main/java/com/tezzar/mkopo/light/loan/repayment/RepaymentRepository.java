package com.tezzar.mkopo.light.loan.repayment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RepaymentRepository extends JpaRepository<Repayment, String> {
    boolean existsByProviderReference(String providerReference);
    List<Repayment> findByLoanAccountIdOrderByPaidAtDesc(String loanAccountId);
}
