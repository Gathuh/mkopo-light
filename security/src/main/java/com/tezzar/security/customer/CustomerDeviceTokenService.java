package com.tezzar.security.customer;

import com.tezzar.security.customer.request.RegisterCustomerDeviceTokenRequest;
import com.tezzar.security.customer.response.CustomerDeviceTokenResponse;
import com.tezzar.security.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CustomerDeviceTokenService {

    private final CustomerProfileRepository customerProfileRepository;
    private final CustomerDeviceTokenRepository deviceTokenRepository;

    @Transactional
    public CustomerDeviceTokenResponse register(String customerProfileId, RegisterCustomerDeviceTokenRequest request) {
        requireProfile(customerProfileId);
        CustomerDeviceToken token = deviceTokenRepository.findByToken(request.token())
                .map(existing -> refreshExisting(existing, customerProfileId, request.platform()))
                .orElseGet(() -> CustomerDeviceToken.builder()
                        .customerProfileId(customerProfileId)
                        .token(request.token())
                        .platform(request.platform())
                        .active(true)
                        .build());
        return CustomerDeviceTokenResponse.fromEntity(deviceTokenRepository.save(token));
    }

    @Transactional
    public void revoke(String customerProfileId, String tokenId) {
        CustomerDeviceToken token = deviceTokenRepository.findByIdAndCustomerProfileId(tokenId, customerProfileId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer device token", tokenId));
        token.setActive(false);
        token.setRevokedAt(LocalDateTime.now());
        deviceTokenRepository.save(token);
    }

    @Transactional(readOnly = true)
    public List<String> findActiveTokens(String customerProfileId) {
        return deviceTokenRepository.findByCustomerProfileIdAndActiveTrue(customerProfileId).stream()
                .map(CustomerDeviceToken::getToken)
                .toList();
    }

    private CustomerDeviceToken refreshExisting(CustomerDeviceToken token, String customerProfileId, String platform) {
        if (!customerProfileId.equals(token.getCustomerProfileId())) {
            throw new IllegalArgumentException("Device token is already registered to another customer profile");
        }
        token.setPlatform(platform);
        token.setActive(true);
        token.setRevokedAt(null);
        token.setLastSeenAt(LocalDateTime.now());
        return token;
    }

    private void requireProfile(String customerProfileId) {
        if (!customerProfileRepository.existsById(customerProfileId)) {
            throw new ResourceNotFoundException("Customer profile", customerProfileId);
        }
    }
}
