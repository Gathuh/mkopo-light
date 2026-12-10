package com.tezzar.security.internal;

import com.tezzar.security.common.ApiResponse;
import com.tezzar.security.customer.CustomerProfileService;
import com.tezzar.security.customer.response.CustomerNotificationContactResponse;
import com.tezzar.security.customer.response.CustomerProfileResponse;
import com.tezzar.security.user.UserService;
import com.tezzar.security.user.response.UserResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Machine-to-machine APIs guarded by the internal service bearer token. */
@RestController
@RequestMapping("/security/internal")
@RequiredArgsConstructor
public class InternalSecurityController {
    private final UserService userService;
    private final CustomerProfileService customerProfileService;

    @GetMapping("/users/{id}")
    public ResponseEntity<ApiResponse<UserResponse>> user(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.success(userService.findById(id), "User retrieved"));
    }

    @GetMapping("/customer-profiles/{id}")
    public ResponseEntity<ApiResponse<CustomerProfileResponse>> profile(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.success(customerProfileService.findById(id), "Customer profile retrieved"));
    }

    @GetMapping("/customer-profiles/user/{userId}")
    public ResponseEntity<ApiResponse<CustomerProfileResponse>> profileByUser(@PathVariable String userId) {
        return ResponseEntity.ok(ApiResponse.success(customerProfileService.findByUserId(userId), "Customer profile retrieved"));
    }

    @GetMapping("/customer-profiles/{id}/notification-contact")
    public ResponseEntity<ApiResponse<CustomerNotificationContactResponse>> notificationContact(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.success(customerProfileService.findNotificationContact(id), "Customer notification contact retrieved"));
    }
}
