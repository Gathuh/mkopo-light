package com.tezzar.notifications.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

import jakarta.annotation.PostConstruct;
import java.io.IOException;

@Configuration
public class FirebaseConfig {

    @Value("${firebase.service-account-path:}")
    private String serviceAccountPath;

    @PostConstruct
    public void initialize() throws IOException {
        if (serviceAccountPath == null || serviceAccountPath.isBlank() || !FirebaseApp.getApps().isEmpty()) {
            return;
        }
        FirebaseOptions options = FirebaseOptions.builder()
                .setCredentials(GoogleCredentials.fromStream(
                        new ClassPathResource(serviceAccountPath.replace("classpath:", "")).getInputStream()))
                .build();
        FirebaseApp.initializeApp(options);
    }
}
