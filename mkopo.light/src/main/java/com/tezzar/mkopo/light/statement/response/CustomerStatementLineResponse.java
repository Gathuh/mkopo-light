package com.tezzar.mkopo.light.statement.response;

import com.tezzar.mkopo.light.statement.CustomerStatementLine;
import com.tezzar.mkopo.light.statement.CustomerStatementLineType;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CustomerStatementLineResponse(String id, String loanAccountId, CustomerStatementLineType lineType,
                                            LocalDate occurredOn, BigDecimal amount, String referenceId,
                                            String description) {
    public static CustomerStatementLineResponse fromEntity(CustomerStatementLine line) {
        return new CustomerStatementLineResponse(line.getId(), line.getLoanAccountId(), line.getLineType(),
                line.getOccurredOn(), line.getAmount(), line.getReferenceId(), line.getDescription());
    }
}
