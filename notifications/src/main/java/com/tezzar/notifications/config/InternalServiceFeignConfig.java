package com.tezzar.notifications.config;

import feign.RequestInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class InternalServiceFeignConfig {
    @Bean
    RequestInterceptor internalServiceTokenInterceptor(@Value("${app.internal-service.token}") String token) {
        return template -> template.header("Authorization", "Bearer " + token);
    }
}
