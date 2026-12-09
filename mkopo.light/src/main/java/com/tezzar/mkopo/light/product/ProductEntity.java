package com.tezzar.mkopo.light.product;

import com.tezzar.mkopo.light.jointables.ProductFee;
import com.tezzar.mkopo.light.product.enums.ProductStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "products")
@Builder
@Getter
@Setter
public class ProductEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    private String productName;

    private String productDescription;

    @Enumerated(EnumType.STRING)
    private ProductStatus productStatus;

    private Boolean capitalized;


    private BigDecimal minimumProductAmount;

    private BigDecimal maximumProductAmount;

    @Builder.Default
    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ProductFee> productFees = new ArrayList<>();

    @Builder.Default
    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ProductTenureOption> tenureOptions = new ArrayList<>();

    private LocalDateTime createdAt;
    private LocalDateTime lastUpdatedAt;
    private String createdBy;
    private String lastUpdatedBy;

    @PrePersist
    public void create() {
        productStatus = ProductStatus.ACTIVE;
        createdAt = LocalDateTime.now();
    }

    @PreUpdate
    public void update() {
        lastUpdatedAt = LocalDateTime.now();

    }
}


