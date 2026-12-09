package com.tezzar.mkopo.light.tenure;

import com.tezzar.mkopo.light.jointables.TenureFee;
import com.tezzar.mkopo.light.product.ProductTenureOption;
import com.tezzar.mkopo.light.tenure.enums.RepaymentStructure;
import com.tezzar.mkopo.light.tenure.enums.TenureStatus;
import com.tezzar.mkopo.light.tenure.enums.TenureType;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "tenure_options")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TenureEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    private Integer tenureValue;

    @Enumerated(EnumType.STRING)
    private TenureType tenureType;

    private BigDecimal minimumProductAmount;

    private BigDecimal maximumProductAmount;

    @Enumerated(EnumType.STRING)
    private RepaymentStructure repaymentStructure;

    private Integer installmentCount;

    private Boolean capitalized;

    @Enumerated(EnumType.STRING)
    private TenureStatus status;

    @Builder.Default
    @OneToMany(mappedBy = "tenure", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<TenureFee> tenureFees = new ArrayList<>();

    @Builder.Default
    @OneToMany(mappedBy = "tenure", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ProductTenureOption> productTenureOptions = new ArrayList<>();


    private LocalDateTime createdAt;
    private LocalDateTime lastUpdatedAt;
    private  String createdBy;
    private  String lastUpdatedBy;

    @PrePersist
    protected void onCreate() {
        if (this.status == null) {
            this.status = TenureStatus.ACTIVE;
        }
        createdAt=LocalDateTime.now();

    }


    @PreUpdate
    public void update() {
        lastUpdatedAt = LocalDateTime.now();

    }
}
