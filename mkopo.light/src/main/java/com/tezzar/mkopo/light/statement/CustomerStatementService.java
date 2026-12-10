package com.tezzar.mkopo.light.statement;

import com.tezzar.mkopo.light.statement.response.CustomerStatementResponse;

import java.time.LocalDate;
import java.util.List;

public interface CustomerStatementService {
    CustomerStatementResponse generate(String customerId, LocalDate cycleStart, LocalDate cycleEnd);
    List<CustomerStatementResponse> findByCustomerId(String customerId);
    CustomerStatementResponse findByCustomerIdAndCycle(String customerId, LocalDate cycleStart, LocalDate cycleEnd);
}
