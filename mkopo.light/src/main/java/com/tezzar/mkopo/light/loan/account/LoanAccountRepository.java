package com.tezzar.mkopo.light.loan.account;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface LoanAccountRepository extends JpaRepository<LoanAccount, String> {
    boolean existsByApplicationId(String applicationId);
    Optional<LoanAccount> findByApplicationId(String applicationId);
    List<LoanAccount> findByCustomerIdOrderByDisbursedAtDesc(String customerId);
    List<LoanAccount> findByStatusIn(List<LoanAccountStatus> statuses);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select account from LoanAccount account where account.id = :id")
    Optional<LoanAccount> findByIdForUpdate(@Param("id") String id);
}
