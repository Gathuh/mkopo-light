package com.tezzar.mkopo.light.statement;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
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
@Table(name = "customer_statements", uniqueConstraints = @UniqueConstraint(
        name = "uk_customer_statement_cycle", columnNames = {"customer_id", "cycle_start", "cycle_end"}))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomerStatement {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;
    @Column(nullable = false, updatable = false) private String customerId;
    @Column(nullable = false, updatable = false) private LocalDate cycleStart;
    @Column(nullable = false, updatable = false) private LocalDate cycleEnd;
    @Column(nullable = false, updatable = false) private LocalDateTime generatedAt;
    @Column(nullable = false, precision = 19, scale = 4, updatable = false) private BigDecimal totalDue;
    @Column(nullable = false, precision = 19, scale = 4, updatable = false) private BigDecimal totalCharges;
    @Column(nullable = false, precision = 19, scale = 4, updatable = false) private BigDecimal totalPayments;
    @Column(nullable = false, precision = 19, scale = 4, updatable = false) private BigDecimal totalOutstanding;
    @Builder.Default
    @OneToMany(mappedBy = "statement", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CustomerStatementLine> lines = new ArrayList<>();
}
