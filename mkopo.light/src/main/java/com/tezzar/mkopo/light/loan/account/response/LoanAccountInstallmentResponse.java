package com.tezzar.mkopo.light.loan.account.response;

import com.tezzar.mkopo.light.loan.account.LoanAccountInstallment;
import com.tezzar.mkopo.light.loan.account.InstallmentStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record LoanAccountInstallmentResponse(
        String id,
        Integer installmentNumber,
        LocalDate contractualDueDate,
        LocalDate dueDate,
        BigDecimal principalDue,
        BigDecimal feeDue,
        BigDecimal totalDue,
        BigDecimal principalPaid,
        BigDecimal feePaid,
        BigDecimal totalPaid,
        BigDecimal outstandingAmount,
        InstallmentStatus status,
        LocalDateTime paidAt,
        LocalDateTime lastPaymentAt,
        Long version
) {
    public static LoanAccountInstallmentResponse fromEntity(LoanAccountInstallment installment) {
        return new LoanAccountInstallmentResponse(
                installment.getId(),
                installment.getInstallmentNumber(),
                installment.getContractualDueDate(),
                installment.getDueDate(),
                installment.getPrincipalDue(),
                installment.getFeeDue(),
                installment.getTotalDue(),
                installment.getPrincipalPaid(),
                installment.getFeePaid(),
                installment.getTotalPaid(),
                installment.getOutstandingAmount(),
                installment.getStatus(),
                installment.getPaidAt(),
                installment.getLastPaymentAt(),
                installment.getVersion()
        );
    }
}
