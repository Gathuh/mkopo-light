package com.tezzar.security.config;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import static org.assertj.core.api.Assertions.assertThat;

class JwtSecurityConfigTest {
    @Test
    void mapsRoleClaimToSpringRoleAuthorityForRbac() {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "HS256").subject("admin-001")
                .claim("roles", List.of("ROLE_ADMIN")).build();

        var authentication = new JwtSecurityConfig().jwtAuthenticationConverter().convert(jwt);

        assertThat(authentication.getAuthorities()).extracting(Object::toString).contains("ROLE_ADMIN");
    }
}
