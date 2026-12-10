package com.tezzar.mkopo.light.loan.account;

import com.tezzar.mkopo.light.fees.enums.FeeType;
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
        name = "loan_account_charges",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_account_charge_idempotency",
                columnNames = {"loan_account_id", "idempotency_key"}
        )
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoanAccountCharge {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "loan_account_id", nullable = false)
    private LoanAccount loanAccount;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fee_snapshot_id", nullable = false)
    private LoanAccountFeeSnapshot feeSnapshot;

    private String installmentId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private AccountChargeType chargeType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private FeeType feeType;

    @Column(nullable = false, updatable = false)
    private LocalDate chargeDate;

    private LocalDate dueDate;

    @Column(nullable = false, precision = 19, scale = 4, updatable = false)
    private BigDecimal amount;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal paidAmount;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal outstandingAmount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AccountChargeStatus status;

    @Column(name = "idempotency_key", nullable = false, updatable = false)
    private String idempotencyKey;

    private LocalDateTime paidAt;

    @Version
    private Long version;

    @PrePersist
    protected void onCreate() {
        if (paidAmount == null) paidAmount = BigDecimal.ZERO;
        if (outstandingAmount == null) outstandingAmount = amount;
        if (status == null) status = AccountChargeStatus.OUTSTANDING;
    }
}
