package com.tezzar.mkopo.light.fees;

import com.tezzar.mkopo.light.fees.enums.CalculationType;
import com.tezzar.mkopo.light.fees.enums.FeeTiming;
import com.tezzar.mkopo.light.fees.enums.FeeRecurrence;
import com.tezzar.mkopo.light.fees.enums.FeeStatus;
import com.tezzar.mkopo.light.fees.enums.FeeType;
import com.tezzar.mkopo.light.jointables.FeeTiered;
import com.tezzar.mkopo.light.jointables.ProductFee;
import com.tezzar.mkopo.light.jointables.TenureFee;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Builder
@Entity
@Table(name = "fees")
@NoArgsConstructor
@AllArgsConstructor
public class FeeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Enumerated(EnumType.STRING)
    private FeeType feeType;

    @Enumerated(EnumType.STRING)
    private CalculationType calculationType;

    private BigDecimal value;

    @Enumerated(EnumType.STRING)
    private FeeTiming timing;

    private Integer triggerDays;

    @Enumerated(EnumType.STRING)
    private FeeRecurrence recurrence;

    @Enumerated(EnumType.STRING)
    private FeeStatus status;

    @Builder.Default
    @OneToMany(mappedBy = "fee", cascade = CascadeType.ALL)
    private List<FeeTiered> tiers = new ArrayList<>();

    @Builder.Default
    @OneToMany(mappedBy = "fee", cascade = CascadeType.ALL)
    private List<ProductFee> productFees = new ArrayList<>();

    @Builder.Default
    @OneToMany(mappedBy = "fee", cascade = CascadeType.ALL)
    private List<TenureFee> tenureFees = new ArrayList<>();


    private LocalDateTime createdAt;
    private LocalDateTime lastUpdatedAt;
    private  String createdBy;
    private  String lastUpdatedBy;

    @PrePersist
    protected void onCreate() {
        if (this.status == null) {
            this.status = FeeStatus.ACTIVE;
        }
        if (this.recurrence == null) {
            this.recurrence = this.feeType == FeeType.DAILY_FEE
                    ? FeeRecurrence.DAILY
                    : FeeRecurrence.ONCE;
        }
        createdAt = LocalDateTime.now();
    }

    @PreUpdate
    public void update() {
        lastUpdatedAt = LocalDateTime.now();

    }
}
