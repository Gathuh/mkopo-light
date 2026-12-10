package com.tezzar.security.user;

import com.tezzar.security.user.enums.UserRole;
import com.tezzar.security.user.request.CreateUserRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {
    @Mock private UserRepository userRepository;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    @Captor private ArgumentCaptor<UserEntity> userCaptor;
    private UserServiceImpl service;

    @Test
    void createUserStoresOnlyABcryptHash() {
        service = new UserServiceImpl(userRepository, passwordEncoder);
        CreateUserRequest request = new CreateUserRequest("Ada", "Customer", "ada@example.test", "+255700000004", "secret-password", UserRole.CUSTOMER);
        when(userRepository.existsByEmail(request.email())).thenReturn(false);
        when(userRepository.save(userCaptor.capture())).thenAnswer(invocation -> invocation.getArgument(0));

        service.createUser(request);

        UserEntity saved = userCaptor.getValue();
        assertThat(saved.getPassword()).isNotEqualTo(request.password()).startsWith("$2");
        assertThat(passwordEncoder.matches(request.password(), saved.getPassword())).isTrue();
    }
}
