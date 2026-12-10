package com.tezzar.security.auth;

import com.tezzar.security.exception.DuplicateResourceException;
import com.tezzar.security.user.UserEntity;
import com.tezzar.security.user.UserRepository;
import com.tezzar.security.user.enums.UserRole;
import com.tezzar.security.user.enums.UserStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;

    @Value("${app.jwt.issuer}")
    private String issuer;
    @Value("${app.jwt.access-token-ttl:PT30M}")
    private Duration accessTokenTtl;

    public void registerCustomer(RegisterCustomerRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new DuplicateResourceException("User", "email", request.email());
        }
        userRepository.save(UserEntity.builder()
                .firstName(request.firstName()).lastName(request.lastName())
                .email(request.email()).phoneNumber(request.phoneNumber())
                .password(passwordEncoder.encode(request.password()))
                .role(UserRole.CUSTOMER).status(UserStatus.ACTIVE).build());
    }

    public TokenResponse login(LoginRequest request) {
        UserEntity user = userRepository.findByEmail(request.email()).orElseThrow(this::invalidCredentials);
        if (user.getStatus() != UserStatus.ACTIVE || !passwordEncoder.matches(request.password(), user.getPassword())) {
            throw invalidCredentials();
        }
        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plus(accessTokenTtl);
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer(issuer).subject(user.getId())
                .issuedAt(issuedAt).expiresAt(expiresAt)
                .claim("roles", List.of("ROLE_" + user.getRole().name()))
                .claim("email", user.getEmail()).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).type("JWT").build(), claims)).getTokenValue();
        return new TokenResponse(token, "Bearer", accessTokenTtl.toSeconds(), user.getId(), user.getRole().name());
    }

    private org.springframework.security.authentication.BadCredentialsException invalidCredentials() {
        return new org.springframework.security.authentication.BadCredentialsException("Invalid email or password");
    }
}
