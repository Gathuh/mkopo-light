package com.tezzar.mkopo.light.statement.response;

import com.tezzar.mkopo.light.statement.CustomerStatement;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record CustomerStatementResponse(String id, String customerId, LocalDate cycleStart, LocalDate cycleEnd,
                                        LocalDateTime generatedAt, BigDecimal totalDue, BigDecimal totalCharges,
                                        BigDecimal totalPayments, BigDecimal totalOutstanding,
                                        List<CustomerStatementLineResponse> lines) {
    public static CustomerStatementResponse fromEntity(CustomerStatement statement) {
        return new CustomerStatementResponse(statement.getId(), statement.getCustomerId(), statement.getCycleStart(),
                statement.getCycleEnd(), statement.getGeneratedAt(), statement.getTotalDue(),
                statement.getTotalCharges(), statement.getTotalPayments(), statement.getTotalOutstanding(),
                statement.getLines().stream().map(CustomerStatementLineResponse::fromEntity).toList());
    }
}
