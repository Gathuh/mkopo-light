package com.tezzar.mkopo.light.limit;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface LoanLimitRepository extends JpaRepository<LoanLimit, String> {
    Optional<LoanLimit> findByCustomerId(String customerId);
    boolean existsByCustomerId(String customerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select loanLimit from LoanLimit loanLimit where loanLimit.customerId = :customerId")
    Optional<LoanLimit> findByCustomerIdForUpdate(@Param("customerId") String customerId);
}
