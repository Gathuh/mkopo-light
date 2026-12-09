package com.tezzar.mkopo.light.loan.application.response;

import com.tezzar.mkopo.light.loan.application.LoanApplicationInstallmentSnapshot;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LoanApplicationInstallmentSnapshotResponse(
        Integer installmentNumber,
        LocalDate contractualDueDate,
        LocalDate dueDate,
        BigDecimal principalDue,
        BigDecimal feeDue,
        BigDecimal totalDue
) {
    public static LoanApplicationInstallmentSnapshotResponse fromEntity(
            LoanApplicationInstallmentSnapshot snapshot) {
        return new LoanApplicationInstallmentSnapshotResponse(
                snapshot.getInstallmentNumber(),
                snapshot.getContractualDueDate(),
                snapshot.getDueDate(),
                snapshot.getPrincipalDue(),
                snapshot.getFeeDue(),
                snapshot.getTotalDue()
        );
    }
}
