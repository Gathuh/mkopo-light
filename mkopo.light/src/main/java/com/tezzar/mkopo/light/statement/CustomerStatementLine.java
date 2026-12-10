package com.tezzar.mkopo.light.statement;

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
import java.time.LocalDate;

@Entity
@Table(name = "customer_statement_lines")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomerStatementLine {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private String id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_statement_id", nullable = false)
    private CustomerStatement statement;
    @Column(nullable = false, updatable = false) private String loanAccountId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, updatable = false) private CustomerStatementLineType lineType;
    @Column(nullable = false, updatable = false) private LocalDate occurredOn;
    @Column(nullable = false, precision = 19, scale = 4, updatable = false) private BigDecimal amount;
    @Column(updatable = false) private String referenceId;
    @Column(nullable = false, length = 500, updatable = false) private String description;
}
