package com.tezzar.security.customer.response;

import com.tezzar.security.customer.CustomerProfile;
import com.tezzar.security.customer.enums.CustomerSegment;
import com.tezzar.security.customer.enums.EmploymentStatus;
import com.tezzar.security.customer.enums.KycStatus;
import com.tezzar.security.customer.enums.PreferredNotificationChannel;
import com.tezzar.security.customer.enums.RiskGrade;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record CustomerProfileResponse(
        String id,
        String userId,
        String customerNumber,
        String nationalId,
        LocalDate dateOfBirth,
        KycStatus kycStatus,
        EmploymentStatus employmentStatus,
        String employerName,
        BigDecimal monthlyIncome,
        BigDecimal monthlyExpenses,
        CustomerSegment customerSegment,
        RiskGrade riskGrade,
        String addressLine1,
        String city,
        String country,
        Boolean emailNotificationsEnabled,
        Boolean smsNotificationsEnabled,
        Boolean pushNotificationsEnabled,
        PreferredNotificationChannel preferredNotificationChannel,
        Boolean consolidatedStatementNotificationsEnabled,
        Integer statementNotificationDay,
        PreferredNotificationChannel statementNotificationChannel,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static CustomerProfileResponse fromEntity(CustomerProfile profile) {
        return new CustomerProfileResponse(
                profile.getId(),
                profile.getUserId(),
                profile.getCustomerNumber(),
                profile.getNationalId(),
                profile.getDateOfBirth(),
                profile.getKycStatus(),
                profile.getEmploymentStatus(),
                profile.getEmployerName(),
                profile.getMonthlyIncome(),
                profile.getMonthlyExpenses(),
                profile.getCustomerSegment(),
                profile.getRiskGrade(),
                profile.getAddressLine1(),
                profile.getCity(),
                profile.getCountry(),
                profile.getEmailNotificationsEnabled(),
                profile.getSmsNotificationsEnabled(),
                profile.getPushNotificationsEnabled(),
                profile.getPreferredNotificationChannel(),
                profile.getConsolidatedStatementNotificationsEnabled(),
                profile.getStatementNotificationDay(),
                profile.getStatementNotificationChannel(),
                profile.getCreatedAt(),
                profile.getUpdatedAt()
        );
    }
}
