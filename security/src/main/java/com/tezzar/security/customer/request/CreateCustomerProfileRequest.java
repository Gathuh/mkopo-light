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

public record CreateCustomerProfileRequest(
        @NotBlank(message = "User ID cannot be blank")
        String userId,

        @NotBlank(message = "National ID cannot be blank")
        String nationalId,

        @NotNull(message = "Date of birth cannot be null")
        @Past(message = "Date of birth must be in the past")
        LocalDate dateOfBirth,

        KycStatus kycStatus,
        EmploymentStatus employmentStatus,
        String employerName,

        @PositiveOrZero(message = "Monthly income cannot be negative")
        BigDecimal monthlyIncome,

        @PositiveOrZero(message = "Monthly expenses cannot be negative")
        BigDecimal monthlyExpenses,

        CustomerSegment customerSegment,
        RiskGrade riskGrade,
        String addressLine1,
        String city,
        String country,
        Boolean emailNotificationsEnabled,
        Boolean smsNotificationsEnabled,
        Boolean pushNotificationsEnabled,
        PreferredNotificationChannel preferredNotificationChannel
) {
}
