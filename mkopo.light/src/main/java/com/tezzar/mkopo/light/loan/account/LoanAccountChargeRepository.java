package com.tezzar.mkopo.light.loan.account;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LoanAccountChargeRepository extends JpaRepository<LoanAccountCharge, String> {
    boolean existsByLoanAccountIdAndIdempotencyKey(String loanAccountId, String idempotencyKey);
    List<LoanAccountCharge> findByLoanAccountIdAndStatusOrderByDueDateAscChargeDateAsc(
            String loanAccountId,
            AccountChargeStatus status);
    List<LoanAccountCharge> findByLoanAccountIdOrderByChargeDateAsc(String loanAccountId);
}
