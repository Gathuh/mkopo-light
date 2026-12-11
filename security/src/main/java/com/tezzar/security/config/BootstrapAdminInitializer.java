package com.tezzar.security.config;

import com.tezzar.security.user.UserEntity;
import com.tezzar.security.user.UserRepository;
import com.tezzar.security.user.enums.UserRole;
import com.tezzar.security.user.enums.UserStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Creates one local-development administrator only when the configured email is absent.
 * Disable it outside development with BOOTSTRAP_ADMIN_ENABLED=false.
 */
@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(prefix = "app.bootstrap-admin", name = "enabled", havingValue = "true", matchIfMissing = true)
public class BootstrapAdminInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.bootstrap-admin.email}")
    private String email;

    @Value("${app.bootstrap-admin.password}")
    private String password;

    @Override
    public void run(ApplicationArguments args) {
        if (userRepository.existsByEmail(email)) {
            return;
        }

        userRepository.save(UserEntity.builder()
                .firstName("Development")
                .lastName("Administrator")
                .email(email)
                .phoneNumber("+255700000001")
                .password(passwordEncoder.encode(password))
                .role(UserRole.ADMIN)
                .status(UserStatus.ACTIVE)
                .build());

        log.warn("Created local bootstrap administrator {}. Change the password or disable bootstrap outside development.", email);
    }
}
