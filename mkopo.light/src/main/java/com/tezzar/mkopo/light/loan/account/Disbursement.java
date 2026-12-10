package com.tezzar.mkopo.light.loan.account;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "disbursements",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_disbursement_application", columnNames = "application_id"),
                @UniqueConstraint(name = "uk_disbursement_reference", columnNames = "provider_reference")
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Disbursement {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "application_id", nullable = false, unique = true, updatable = false)
    private String applicationId;

    @Column(name = "loan_account_id", nullable = false, unique = true, updatable = false)
    private String loanAccountId;

    @Column(nullable = false, precision = 19, scale = 4, updatable = false)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private DisbursementProvider provider;

    @Column(nullable = false, updatable = false)
    private String destinationReference;

    @Column(name = "provider_reference", nullable = false, unique = true, updatable = false)
    private String providerReference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DisbursementStatus status;

    @Column(nullable = false, updatable = false)
    private String disbursedByUserId;

    @Column(nullable = false, updatable = false)
    private LocalDateTime requestedAt;

    private LocalDateTime completedAt;
    private String failureReason;

    @PrePersist
    protected void onCreate() {
        if (requestedAt == null) requestedAt = LocalDateTime.now();
        if (status == null) status = DisbursementStatus.PENDING;
    }
}
