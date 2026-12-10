package com.tezzar.mkopo.light.loan.application;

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
        name = "loan_applications",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_loan_application_number",
                columnNames = "application_number"
        )
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoanApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "application_number", nullable = false, unique = true, updatable = false)
    private String applicationNumber;

    @Column(nullable = false, updatable = false)
    private String customerId;

    @Column(nullable = false, updatable = false)
    private String customerNumber;

    @Column(nullable = false, updatable = false)
    private String customerKycStatus;

    @Column(nullable = false, updatable = false)
    private String customerSegment;

    @Column(nullable = false, updatable = false)
    private String customerRiskGrade;

    @Column(nullable = false, updatable = false)
    private String productId;

    @Column(nullable = false, updatable = false)
    private String productName;

    @Column(nullable = false, updatable = false)
    private String tenureId;

    @Column(nullable = false, precision = 19, scale = 4, updatable = false)
    private BigDecimal requestedPrincipal;

    @Column(nullable = false, precision = 19, scale = 4, updatable = false)
    private BigDecimal reservedAmount;

    @Column(nullable = false, precision = 19, scale = 4, updatable = false)
    private BigDecimal effectiveMinimumAmount;

    @Column(nullable = false, precision = 19, scale = 4, updatable = false)
    private BigDecimal effectiveMaximumAmount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private BillingType billingType;

    private Integer consolidatedDueDay;

    @Column(nullable = false, updatable = false)
    private Boolean capitalized;

    @Column(nullable = false, precision = 19, scale = 4, updatable = false)
    private BigDecimal upfrontFeeTotal;

    @Column(nullable = false, precision = 19, scale = 4, updatable = false)
    private BigDecimal capitalizedFeeTotal;

    @Column(nullable = false, precision = 19, scale = 4, updatable = false)
    private BigDecimal deferredFeeTotal;

    @Column(nullable = false, precision = 19, scale = 4, updatable = false)
    private BigDecimal netDisbursement;

    @Column(nullable = false, precision = 19, scale = 4, updatable = false)
    private BigDecimal totalRepayable;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private RepaymentStructure repaymentStructure;

    @Column(nullable = false, updatable = false)
    private LocalDate pricingDate;

    @Column(nullable = false, updatable = false)
    private LocalDate contractualMaturityDate;

    @Column(nullable = false, updatable = false)
    private LocalDate maturityDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LoanApplicationStatus status;

    @Column(nullable = false, updatable = false)
    private LocalDateTime submittedAt;

    private LocalDateTime approvedAt;
    private String approvedByUserId;
    private LocalDateTime disbursedAt;
    private String loanAccountId;
    private LocalDateTime rejectedAt;
    private String rejectedByUserId;
    private String rejectionReason;
    private LocalDateTime cancelledAt;
    private String cancelledByUserId;
    private String cancellationReason;

    @Version
    private Long version;

    @Builder.Default
    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<LoanApplicationFeeSnapshot> feeSnapshots = new ArrayList<>();

    @Builder.Default
    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<LoanApplicationInstallmentSnapshot> installmentSnapshots = new ArrayList<>();

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
        if (status == null) status = LoanApplicationStatus.DRAFT;
        if (submittedAt == null && status == LoanApplicationStatus.SUBMITTED) {
            submittedAt = now;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
