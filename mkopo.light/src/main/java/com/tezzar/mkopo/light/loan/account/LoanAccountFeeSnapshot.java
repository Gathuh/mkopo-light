package com.tezzar.mkopo.light.loan.account;

import com.tezzar.mkopo.light.fees.enums.CalculationType;
import com.tezzar.mkopo.light.fees.enums.FeeRecurrence;
import com.tezzar.mkopo.light.fees.enums.FeeTiming;
import com.tezzar.mkopo.light.fees.enums.FeeType;
import com.tezzar.mkopo.light.jointables.enums.FeeResolutionMode;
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
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(
        name = "loan_account_fee_snapshots",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_account_fee_snapshot",
                columnNames = {"loan_account_id", "source_fee_id"}
        )
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoanAccountFeeSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "loan_account_id", nullable = false)
    private LoanAccount loanAccount;

    @Column(name = "source_fee_id", nullable = false, updatable = false)
    private String sourceFeeId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private FeeType feeType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private CalculationType calculationType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private FeeTiming timing;

    @Column(precision = 19, scale = 4, updatable = false)
    private BigDecimal configuredValue;

    @Column(nullable = false, precision = 19, scale = 4, updatable = false)
    private BigDecimal calculatedAmount;

    private Integer triggerDays;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private FeeRecurrence recurrence;

    @Column(nullable = false, updatable = false)
    private Boolean capitalized;

    @Column(nullable = false, updatable = false)
    private Boolean contingent;

    @Column(nullable = false, updatable = false)
    private Boolean includedInTotalRepayable;

    @Column(nullable = false, updatable = false)
    private String source;

    @Enumerated(EnumType.STRING)
    private FeeResolutionMode resolutionMode;
}
