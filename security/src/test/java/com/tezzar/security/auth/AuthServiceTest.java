package com.tezzar.security.auth;

import com.tezzar.security.user.UserEntity;
import com.tezzar.security.user.UserRepository;
import com.tezzar.security.user.enums.UserRole;
import com.tezzar.security.user.enums.UserStatus;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthServiceTest {
    @Test
    void loginAcceptsBcryptPasswordAndIssuesTokenWithRole() {
        UserRepository users = mock(UserRepository.class);
        JwtEncoder encoder = mock(JwtEncoder.class);
        BCryptPasswordEncoder passwords = new BCryptPasswordEncoder();
        UserEntity user = UserEntity.builder().id("customer-user-001").email("customer@example.test")
                .password(passwords.encode("password")).role(UserRole.CUSTOMER).status(UserStatus.ACTIVE).build();
        when(users.findByEmail(user.getEmail())).thenReturn(java.util.Optional.of(user));
        when(encoder.encode(any())).thenReturn(new Jwt("signed-token", Instant.now(), Instant.now().plusSeconds(60), Map.of("alg", "HS256"), Map.of("sub", user.getId())));
        AuthService service = new AuthService(users, passwords, encoder);
        ReflectionTestUtils.setField(service, "issuer", "test-issuer");
        ReflectionTestUtils.setField(service, "accessTokenTtl", java.time.Duration.ofMinutes(30));

        TokenResponse token = service.login(new LoginRequest(user.getEmail(), "password"));

        assertThat(token.accessToken()).isEqualTo("signed-token");
        assertThat(token.role()).isEqualTo("CUSTOMER");
        verify(encoder).encode(any());
    }

    @Test
    void loginRejectsNonActiveUserEvenWithCorrectPassword() {
        UserRepository users = mock(UserRepository.class);
        BCryptPasswordEncoder passwords = new BCryptPasswordEncoder();
        UserEntity user = UserEntity.builder().email("suspended@example.test").password(passwords.encode("password"))
                .role(UserRole.CUSTOMER).status(UserStatus.SUSPENDED).build();
        when(users.findByEmail(user.getEmail())).thenReturn(java.util.Optional.of(user));
        AuthService service = new AuthService(users, passwords, mock(JwtEncoder.class));

        assertThatThrownBy(() -> service.login(new LoginRequest(user.getEmail(), "password"))).isInstanceOf(BadCredentialsException.class);
    }
}
