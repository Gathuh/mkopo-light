package com.tezzar.mkopo.light.loan.account;

import com.tezzar.mkopo.light.loan.pricing.BillingType;
import com.tezzar.mkopo.light.tenure.enums.RepaymentStructure;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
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
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "loan_accounts",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_loan_account_number", columnNames = "account_number"),
                @UniqueConstraint(name = "uk_loan_account_application", columnNames = "application_id")
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoanAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "account_number", nullable = false, unique = true, updatable = false)
    private String accountNumber;

    @Column(name = "application_id", nullable = false, unique = true, updatable = false)
    private String applicationId;

    @Column(nullable = false, updatable = false)
    private String customerId;

    @Column(nullable = false, updatable = false)
    private String customerNumber;

    @Column(nullable = false, updatable = false)
    private String productId;

    @Column(nullable = false, updatable = false)
    private String productName;

    @Column(nullable = false, updatable = false)
    private String tenureId;

    @Column(nullable = false, precision = 19, scale = 4, updatable = false)
    private BigDecimal principalAmount;

    @Column(nullable = false, precision = 19, scale = 4, updatable = false)
    private BigDecimal netDisbursement;

    @Column(nullable = false, precision = 19, scale = 4, updatable = false)
    private BigDecimal totalRepayable;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal outstandingBalance;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal totalRepaid;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private BillingType billingType;

    private Integer consolidatedDueDay;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private RepaymentStructure repaymentStructure;

    @Column(nullable = false, updatable = false)
    private LocalDate contractualMaturityDate;

    @Column(nullable = false, updatable = false)
    private LocalDate maturityDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LoanAccountStatus status;

    @Column(nullable = false, updatable = false)
    private LocalDateTime disbursedAt;

    @Column(nullable = false, updatable = false)
    private String disbursedByUserId;

    @Version
    private Long version;

    @Builder.Default
    @OneToMany(mappedBy = "loanAccount", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<LoanAccountInstallment> installments = new ArrayList<>();

    @Builder.Default
    @OneToMany(mappedBy = "loanAccount", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<LoanAccountFeeSnapshot> feeSnapshots = new ArrayList<>();

    @Builder.Default
    @OneToMany(mappedBy = "loanAccount", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<LoanAccountCharge> charges = new ArrayList<>();

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
        if (status == null) status = LoanAccountStatus.ACTIVE;
        if (outstandingBalance == null) outstandingBalance = totalRepayable;
        if (totalRepaid == null) totalRepaid = BigDecimal.ZERO;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
