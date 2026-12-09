package com.tezzar.security.customer.request;

import com.tezzar.security.customer.enums.CustomerSegment;
import com.tezzar.security.customer.enums.EmploymentStatus;
import com.tezzar.security.customer.enums.KycStatus;
import com.tezzar.security.customer.enums.PreferredNotificationChannel;
import com.tezzar.security.customer.enums.RiskGrade;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.time.LocalDate;

public record UpdateCustomerProfileRequest(
        @NotBlank(message = "National ID cannot be blank")
        String nationalId,

        @NotNull(message = "Date of birth cannot be null")
        @Past(message = "Date of birth must be in the past")
        LocalDate dateOfBirth,

        @NotNull(message = "KYC status cannot be null")
        KycStatus kycStatus,
        EmploymentStatus employmentStatus,
        String employerName,

        @PositiveOrZero(message = "Monthly income cannot be negative")
        BigDecimal monthlyIncome,

        @PositiveOrZero(message = "Monthly expenses cannot be negative")
        BigDecimal monthlyExpenses,

        @NotNull(message = "Customer segment cannot be null")
        CustomerSegment customerSegment,

        @NotNull(message = "Risk grade cannot be null")
        RiskGrade riskGrade,
        String addressLine1,
        String city,
        String country,
        @NotNull(message = "Email notification preference cannot be null")
        Boolean emailNotificationsEnabled,

        @NotNull(message = "SMS notification preference cannot be null")
        Boolean smsNotificationsEnabled,

        @NotNull(message = "Push notification preference cannot be null")
        Boolean pushNotificationsEnabled,

        @NotNull(message = "Preferred notification channel cannot be null")
        PreferredNotificationChannel preferredNotificationChannel
) {
}
