package com.tezzar.mkopo.light.statement;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface CustomerStatementRepository extends JpaRepository<CustomerStatement, String> {
    Optional<CustomerStatement> findByCustomerIdAndCycleStartAndCycleEnd(
            String customerId, LocalDate cycleStart, LocalDate cycleEnd);
    List<CustomerStatement> findByCustomerIdOrderByCycleEndDesc(String customerId);
}
