package com.tezzar.mkopo.light.loan.application;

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
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "loan_application_fee_snapshots")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoanApplicationFeeSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false)
    private LoanApplication application;

    @Column(nullable = false)
    private String feeId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FeeType feeType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CalculationType calculationType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FeeTiming timing;

    @Column(precision = 19, scale = 4)
    private BigDecimal configuredValue;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal calculatedAmount;

    private Integer triggerDays;

    @Enumerated(EnumType.STRING)
    private FeeRecurrence recurrence;

    @Column(nullable = false)
    private Boolean capitalized;

    @Column(nullable = false)
    private Boolean contingent;

    @Column(nullable = false)
    private Boolean includedInTotalRepayable;

    @Column(nullable = false)
    private String source;

    @Enumerated(EnumType.STRING)
    private FeeResolutionMode resolutionMode;
}
