package com.tezzar.mkopo.light.limit;

import com.tezzar.mkopo.light.exception.BusinessValidationException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "loan_limits")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoanLimit {

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false, unique = true)
    private String customerId;

    @Column(name = "max_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal approvedLimit;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal reservedExposure;

    @Column(name = "current_exposure", nullable = false, precision = 19, scale = 4)
    private BigDecimal utilizedExposure;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal availableLimit;

    @Version
    private Long version;

    private String notes;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
        if (reservedExposure == null) reservedExposure = ZERO;
        if (utilizedExposure == null) utilizedExposure = ZERO;
        recalculateAvailableLimit();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
        recalculateAvailableLimit();
    }

    public void reserve(BigDecimal amount) {
        validatePositiveAmount(amount, "Reservation amount");
        if (amount.compareTo(availableLimit) > 0) {
            throw new BusinessValidationException(
                    "Requested reservation " + amount
                            + " exceeds available limit " + availableLimit);
        }
        reservedExposure = reservedExposure.add(amount);
        recalculateAvailableLimit();
    }

    public void releaseReservation(BigDecimal amount) {
        validatePositiveAmount(amount, "Reservation release amount");
        if (amount.compareTo(reservedExposure) > 0) {
            throw new BusinessValidationException(
                    "Reservation release exceeds reserved exposure");
        }
        reservedExposure = reservedExposure.subtract(amount);
        recalculateAvailableLimit();
    }

    public void utilizeReserved(BigDecimal amount) {
        validatePositiveAmount(amount, "Utilization amount");
        if (amount.compareTo(reservedExposure) > 0) {
            throw new BusinessValidationException(
                    "Utilization exceeds reserved exposure");
        }
        reservedExposure = reservedExposure.subtract(amount);
        utilizedExposure = utilizedExposure.add(amount);
        recalculateAvailableLimit();
    }

    public void reduceUtilized(BigDecimal amount) {
        validatePositiveAmount(amount, "Utilized exposure reduction amount");
        if (amount.compareTo(utilizedExposure) > 0) {
            throw new BusinessValidationException(
                    "Utilized exposure reduction exceeds utilized exposure");
        }
        utilizedExposure = utilizedExposure.subtract(amount);
        recalculateAvailableLimit();
    }

    public void updateApprovedLimit(BigDecimal approvedLimit) {
        validatePositiveAmount(approvedLimit, "Approved limit");
        this.approvedLimit = approvedLimit;
        recalculateAvailableLimit();
    }

    private void recalculateAvailableLimit() {
        BigDecimal approved = approvedLimit != null ? approvedLimit : ZERO;
        BigDecimal reserved = reservedExposure != null ? reservedExposure : ZERO;
        BigDecimal utilized = utilizedExposure != null ? utilizedExposure : ZERO;
        availableLimit = approved.subtract(reserved).subtract(utilized);
        if (availableLimit.compareTo(ZERO) < 0) {
            availableLimit = ZERO;
        }
    }

    private void validatePositiveAmount(BigDecimal amount, String fieldName) {
        if (amount == null || amount.compareTo(ZERO) <= 0) {
            throw new BusinessValidationException(fieldName + " must be greater than zero");
        }
    }
}
