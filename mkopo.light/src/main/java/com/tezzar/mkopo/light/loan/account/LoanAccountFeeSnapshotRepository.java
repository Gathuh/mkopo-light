package com.tezzar.mkopo.light.loan.account;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LoanAccountFeeSnapshotRepository extends JpaRepository<LoanAccountFeeSnapshot, String> {
    List<LoanAccountFeeSnapshot> findByLoanAccountId(String loanAccountId);
}
