package com.tezzar.mkopo.light.config;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class JwtSecurityConfig {
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable()).sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health", "/actuator/info", "/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers("/mkopo/products/**", "/mkopo/fees/**", "/mkopo/tenures/**").hasAnyRole("ADMIN", "LOAN_OFFICER")
                        .requestMatchers("/mkopo/loan-limits/**", "/mkopo/repayments/**").hasAnyRole("ADMIN", "LOAN_OFFICER")
                        .requestMatchers(org.springframework.http.HttpMethod.POST, "/mkopo/loan-applications").hasRole("CUSTOMER")
                        .requestMatchers("/mkopo/loan-applications/*/approve", "/mkopo/loan-applications/*/reject").hasAnyRole("ADMIN", "LOAN_OFFICER")
                        .requestMatchers("/mkopo/loan-applications/**", "/mkopo/loan-accounts/**", "/mkopo/customer-statements/**", "/mkopo/pricing/**").authenticated()
                        .anyRequest().denyAll())
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())));
        return http.build();
    }
    @Bean JwtDecoder jwtDecoder(@Value("${app.jwt.secret}") String secret) { return NimbusJwtDecoder.withSecretKey(key(secret)).macAlgorithm(MacAlgorithm.HS256).build(); }
    @Bean Converter<Jwt, org.springframework.security.authentication.AbstractAuthenticationToken> jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter(); authorities.setAuthoritiesClaimName("roles"); authorities.setAuthorityPrefix("");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter(); converter.setJwtGrantedAuthoritiesConverter(authorities); return converter;
    }
    private SecretKey key(String encoded) { return new SecretKeySpec(Base64.getDecoder().decode(encoded), "HmacSHA256"); }
}
