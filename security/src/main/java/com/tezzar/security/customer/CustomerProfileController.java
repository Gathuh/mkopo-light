package com.tezzar.security.customer;

import com.tezzar.security.common.ApiResponse;
import com.tezzar.security.customer.request.CreateCustomerProfileRequest;
import com.tezzar.security.customer.request.RegisterCustomerDeviceTokenRequest;
import com.tezzar.security.customer.request.UpdateCustomerProfileRequest;
import com.tezzar.security.customer.request.UpdateStatementNotificationPreferenceRequest;
import com.tezzar.security.customer.response.CustomerDeviceTokenResponse;
import com.tezzar.security.customer.response.CustomerProfileResponse;
import com.tezzar.security.customer.response.CustomerNotificationContactResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/security/customer-profiles")
@RequiredArgsConstructor
@Tag(name = "Customer Profiles", description = "Manage lending-specific customer profiles")
public class CustomerProfileController {

    private final CustomerProfileService customerProfileService;
    private final CustomerDeviceTokenService customerDeviceTokenService;

    @PostMapping
    @Operation(summary = "Create a customer profile",
            description = "Creates a lending profile for an ACTIVE user with CUSTOMER role")
    public ResponseEntity<ApiResponse<CustomerProfileResponse>> createProfile(
            @Valid @RequestBody CreateCustomerProfileRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        customerProfileService.createProfile(request),
                        "Customer profile created successfully"));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get customer profile by ID")
    public ResponseEntity<ApiResponse<CustomerProfileResponse>> getProfile(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.success(
                customerProfileService.findById(id),
                "Customer profile retrieved successfully"));
    }

    @GetMapping("/{id}/notification-contact")
    @Operation(summary = "Get the minimal internal notification contact for a customer profile")
    public ResponseEntity<ApiResponse<CustomerNotificationContactResponse>> getNotificationContact(
            @PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.success(
                customerProfileService.findNotificationContact(id),
                "Customer notification contact retrieved successfully"));
    }

    @PutMapping("/{id}/statement-notification-preference")
    @Operation(summary = "Update customer statement notification preference")
    public ResponseEntity<ApiResponse<CustomerProfileResponse>> updateStatementNotificationPreference(
            @PathVariable String id,
            @Valid @RequestBody UpdateStatementNotificationPreferenceRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                customerProfileService.updateStatementNotificationPreference(id, request),
                "Statement notification preference updated successfully"));
    }

    @PostMapping("/{id}/device-tokens")
    @Operation(summary = "Register or refresh a customer device token")
    public ResponseEntity<ApiResponse<CustomerDeviceTokenResponse>> registerDeviceToken(
            @PathVariable String id,
            @Valid @RequestBody RegisterCustomerDeviceTokenRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(
                customerDeviceTokenService.register(id, request),
                "Customer device token registered successfully"));
    }

    @DeleteMapping("/{id}/device-tokens/{tokenId}")
    @Operation(summary = "Revoke a customer device token")
    public ResponseEntity<Void> revokeDeviceToken(
            @PathVariable String id,
            @PathVariable String tokenId) {
        customerDeviceTokenService.revoke(id, tokenId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/user/{userId}")
    @Operation(summary = "Get customer profile by user ID")
    public ResponseEntity<ApiResponse<CustomerProfileResponse>> getProfileByUserId(
            @PathVariable String userId) {
        return ResponseEntity.ok(ApiResponse.success(
                customerProfileService.findByUserId(userId),
                "Customer profile retrieved successfully"));
    }

    @GetMapping
    @Operation(summary = "Get all customer profiles")
    public ResponseEntity<ApiResponse<List<CustomerProfileResponse>>> getAllProfiles() {
        return ResponseEntity.ok(ApiResponse.success(
                customerProfileService.findAll(),
                "Customer profiles retrieved successfully"));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a customer profile")
    public ResponseEntity<ApiResponse<CustomerProfileResponse>> updateProfile(
            @PathVariable String id,
            @Valid @RequestBody UpdateCustomerProfileRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                customerProfileService.updateProfile(id, request),
                "Customer profile updated successfully"));
    }
}
