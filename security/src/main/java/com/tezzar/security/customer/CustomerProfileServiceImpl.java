package com.tezzar.security.customer;

import com.tezzar.security.customer.request.CreateCustomerProfileRequest;
import com.tezzar.security.customer.request.UpdateCustomerProfileRequest;
import com.tezzar.security.customer.request.UpdateStatementNotificationPreferenceRequest;
import com.tezzar.security.customer.response.CustomerProfileResponse;
import com.tezzar.security.customer.response.CustomerNotificationContactResponse;
import com.tezzar.security.exception.DuplicateResourceException;
import com.tezzar.security.exception.ResourceNotFoundException;
import com.tezzar.security.user.UserEntity;
import com.tezzar.security.user.UserService;
import com.tezzar.security.user.enums.UserRole;
import com.tezzar.security.user.enums.UserStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CustomerProfileServiceImpl implements CustomerProfileService {

    private final CustomerProfileRepository customerProfileRepository;
    private final UserService userService;
    private final CustomerDeviceTokenService deviceTokenService;

    @Override
    @Transactional
    public CustomerProfileResponse createProfile(CreateCustomerProfileRequest request) {
        validateEligibleCustomer(request.userId());

        if (customerProfileRepository.existsByUserId(request.userId())) {
            throw new DuplicateResourceException("Customer profile", "userId", request.userId());
        }
        if (customerProfileRepository.existsByNationalId(request.nationalId())) {
            throw new DuplicateResourceException("Customer profile", "nationalId", request.nationalId());
        }

        CustomerProfile profile = CustomerProfile.builder()
                .userId(request.userId())
                .customerNumber(generateCustomerNumber())
                .nationalId(request.nationalId())
                .dateOfBirth(request.dateOfBirth())
                .kycStatus(request.kycStatus())
                .employmentStatus(request.employmentStatus())
                .employerName(request.employerName())
                .monthlyIncome(request.monthlyIncome())
                .monthlyExpenses(request.monthlyExpenses())
                .customerSegment(request.customerSegment())
                .riskGrade(request.riskGrade())
                .addressLine1(request.addressLine1())
                .city(request.city())
                .country(request.country())
                .emailNotificationsEnabled(request.emailNotificationsEnabled())
                .smsNotificationsEnabled(request.smsNotificationsEnabled())
                .pushNotificationsEnabled(request.pushNotificationsEnabled())
                .preferredNotificationChannel(request.preferredNotificationChannel())
                .build();

        return CustomerProfileResponse.fromEntity(customerProfileRepository.save(profile));
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerProfileResponse findById(String id) {
        return CustomerProfileResponse.fromEntity(getProfileOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerNotificationContactResponse findNotificationContact(String id) {
        CustomerProfile profile = getProfileOrThrow(id);
        UserEntity user = userService.findEntityById(profile.getUserId());
        return new CustomerNotificationContactResponse(
                profile.getId(), profile.getUserId(), profile.getCustomerSegment().name(),
                user.getEmail(), user.getPhoneNumber(),
                Boolean.TRUE.equals(profile.getEmailNotificationsEnabled()),
                Boolean.TRUE.equals(profile.getSmsNotificationsEnabled()),
                Boolean.TRUE.equals(profile.getPushNotificationsEnabled()),
                profile.getPreferredNotificationChannel().name(),
                Boolean.TRUE.equals(profile.getConsolidatedStatementNotificationsEnabled()),
                profile.getStatementNotificationDay(),
                profile.getStatementNotificationChannel().name(),
                deviceTokenService.findActiveTokens(profile.getId()));
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerProfileResponse findByUserId(String userId) {
        validateEligibleCustomer(userId);
        return CustomerProfileResponse.fromEntity(customerProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile for user", userId)));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CustomerProfileResponse> findAll() {
        return customerProfileRepository.findAll().stream()
                .map(CustomerProfileResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional
    public CustomerProfileResponse updateProfile(String id, UpdateCustomerProfileRequest request) {
        CustomerProfile profile = getProfileOrThrow(id);
        validateEligibleCustomer(profile.getUserId());

        if (!profile.getNationalId().equals(request.nationalId())
                && customerProfileRepository.existsByNationalId(request.nationalId())) {
            throw new DuplicateResourceException("Customer profile", "nationalId", request.nationalId());
        }

        profile.setNationalId(request.nationalId());
        profile.setDateOfBirth(request.dateOfBirth());
        profile.setKycStatus(request.kycStatus());
        profile.setEmploymentStatus(request.employmentStatus());
        profile.setEmployerName(request.employerName());
        profile.setMonthlyIncome(request.monthlyIncome());
        profile.setMonthlyExpenses(request.monthlyExpenses());
        profile.setCustomerSegment(request.customerSegment());
        profile.setRiskGrade(request.riskGrade());
        profile.setAddressLine1(request.addressLine1());
        profile.setCity(request.city());
        profile.setCountry(request.country());
        profile.setEmailNotificationsEnabled(request.emailNotificationsEnabled());
        profile.setSmsNotificationsEnabled(request.smsNotificationsEnabled());
        profile.setPushNotificationsEnabled(request.pushNotificationsEnabled());
        profile.setPreferredNotificationChannel(request.preferredNotificationChannel());

        return CustomerProfileResponse.fromEntity(customerProfileRepository.save(profile));
    }

    @Override
    @Transactional
    public CustomerProfileResponse updateStatementNotificationPreference(
            String id, UpdateStatementNotificationPreferenceRequest request) {
        CustomerProfile profile = getProfileOrThrow(id);
        profile.setConsolidatedStatementNotificationsEnabled(request.enabled());
        if (request.notificationDay() != null) {
            profile.setStatementNotificationDay(request.notificationDay());
        }
        if (request.notificationChannel() != null) {
            profile.setStatementNotificationChannel(request.notificationChannel());
        }
        return CustomerProfileResponse.fromEntity(customerProfileRepository.save(profile));
    }

    private void validateEligibleCustomer(String userId) {
        UserEntity user = userService.findEntityById(userId);

        if (user.getRole() != UserRole.CUSTOMER) {
            throw new IllegalArgumentException("User must have CUSTOMER role to own a customer profile");
        }
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new IllegalArgumentException("Customer user account must be ACTIVE");
        }
    }

    private CustomerProfile getProfileOrThrow(String id) {
        return customerProfileRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile", id));
    }

    private String generateCustomerNumber() {
        return "CUST-" + UUID.randomUUID().toString()
                .replace("-", "")
                .substring(0, 10)
                .toUpperCase();
    }
}
