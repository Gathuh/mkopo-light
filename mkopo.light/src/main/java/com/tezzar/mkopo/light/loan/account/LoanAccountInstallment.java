package com.tezzar.mkopo.light.loan.account;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "loan_account_installments",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_account_installment_number",
                columnNames = {"loan_account_id", "installment_number"}
        )
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoanAccountInstallment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "loan_account_id", nullable = false)
    private LoanAccount loanAccount;

    @Column(name = "installment_number", nullable = false)
    private Integer installmentNumber;

    @Column(nullable = false, updatable = false)
    private LocalDate contractualDueDate;

    @Column(nullable = false, updatable = false)
    private LocalDate dueDate;

    @Column(nullable = false, precision = 19, scale = 4, updatable = false)
    private BigDecimal principalDue;

    @Column(nullable = false, precision = 19, scale = 4, updatable = false)
    private BigDecimal feeDue;

    @Column(nullable = false, precision = 19, scale = 4, updatable = false)
    private BigDecimal totalDue;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal principalPaid;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal feePaid;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal totalPaid;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal outstandingAmount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InstallmentStatus status;

    private LocalDateTime paidAt;
    private LocalDateTime lastPaymentAt;

    @Version
    private Long version;

    @PrePersist
    protected void onCreate() {
        if (principalPaid == null) principalPaid = BigDecimal.ZERO;
        if (feePaid == null) feePaid = BigDecimal.ZERO;
        if (totalPaid == null) totalPaid = BigDecimal.ZERO;
        if (outstandingAmount == null) outstandingAmount = totalDue;
        if (status == null) status = InstallmentStatus.PENDING;
    }
}
