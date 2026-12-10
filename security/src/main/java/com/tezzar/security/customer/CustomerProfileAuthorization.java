package com.tezzar.security.customer;

import com.tezzar.security.customer.response.CustomerProfileResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

@Component("customerProfileAuthorization")
@RequiredArgsConstructor
public class CustomerProfileAuthorization {
    private final CustomerProfileService customerProfileService;

    public boolean canAccess(String profileId, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }
        boolean staff = authentication.getAuthorities().stream().anyMatch(authority ->
                authority.getAuthority().equals("ROLE_ADMIN") || authority.getAuthority().equals("ROLE_LOAN_OFFICER"));
        if (staff) {
            return true;
        }
        if (!(authentication instanceof JwtAuthenticationToken jwt)) {
            return false;
        }
        CustomerProfileResponse profile = customerProfileService.findById(profileId);
        return profile.userId().equals(jwt.getToken().getSubject());
    }
}
