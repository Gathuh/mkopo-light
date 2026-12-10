package com.tezzar.security.customer;

import com.tezzar.security.customer.enums.CustomerSegment;
import com.tezzar.security.customer.enums.EmploymentStatus;
import com.tezzar.security.customer.enums.KycStatus;
import com.tezzar.security.customer.enums.PreferredNotificationChannel;
import com.tezzar.security.customer.enums.RiskGrade;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "customer_profiles")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomerProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false, unique = true, updatable = false)
    private String userId;

    @Column(nullable = false, unique = true, updatable = false)
    private String customerNumber;

    @Column(nullable = false, unique = true)
    private String nationalId;

    @Column(nullable = false)
    private LocalDate dateOfBirth;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private KycStatus kycStatus;

    @Enumerated(EnumType.STRING)
    private EmploymentStatus employmentStatus;

    private String employerName;

    @Column(precision = 19, scale = 4)
    private BigDecimal monthlyIncome;

    @Column(precision = 19, scale = 4)
    private BigDecimal monthlyExpenses;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CustomerSegment customerSegment;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RiskGrade riskGrade;

    private String addressLine1;
    private String city;
    private String country;

    @Column(nullable = false)
    private Boolean emailNotificationsEnabled;

    @Column(nullable = false)
    private Boolean smsNotificationsEnabled;

    @Column(nullable = false)
    private Boolean pushNotificationsEnabled;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PreferredNotificationChannel preferredNotificationChannel;

    @Column(nullable = false)
    private Integer statementNotificationDay;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PreferredNotificationChannel statementNotificationChannel;

    @Column(nullable = false)
    private Boolean consolidatedStatementNotificationsEnabled;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
        if (kycStatus == null) kycStatus = KycStatus.PENDING;
        if (customerSegment == null) customerSegment = CustomerSegment.STANDARD;
        if (riskGrade == null) riskGrade = RiskGrade.UNASSESSED;
        if (emailNotificationsEnabled == null) emailNotificationsEnabled = true;
        if (smsNotificationsEnabled == null) smsNotificationsEnabled = true;
        if (pushNotificationsEnabled == null) pushNotificationsEnabled = false;
        if (preferredNotificationChannel == null) {
            preferredNotificationChannel = PreferredNotificationChannel.SMS;
        }
        if (statementNotificationDay == null) statementNotificationDay = 1;
        if (statementNotificationChannel == null) statementNotificationChannel = preferredNotificationChannel;
        if (consolidatedStatementNotificationsEnabled == null) {
            consolidatedStatementNotificationsEnabled = false;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
