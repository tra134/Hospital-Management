package com.Hospital.api.integration.firebase;

import com.google.auth.oauth2.AccessToken;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.FirebaseMessaging;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Date;

@Slf4j
@Configuration
@ConditionalOnProperty(name = "firebase.enabled", havingValue = "false", matchIfMissing = true)
public class FirebaseFallbackConfig {

    @Bean
    public FirebaseMessaging firebaseMessaging() {
        log.warn("Firebase is DISABLED. OTP send endpoints will not work. Using dummy FirebaseMessaging.");

        try {
            if (FirebaseApp.getApps().isEmpty()) {
                GoogleCredentials credentials = GoogleCredentials.create(
                        // google-auth AccessToken constructor requires java.util.Date
                        new AccessToken("dummy-token", new Date())
                );
                FirebaseOptions options = FirebaseOptions.builder()
                        .setProjectId("dummy-project-id")
                        .setCredentials(credentials)
                        .build();
                FirebaseApp.initializeApp(options);
            }
            return FirebaseMessaging.getInstance();
        } catch (Exception e) {
            log.error("Failed to create dummy FirebaseMessaging: {}", e.getMessage());
            return null;
        }
    }
}
