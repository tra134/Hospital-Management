package com.Hospital.api.services.impl;

import com.Hospital.api.entity.Account;
import com.Hospital.api.services.IFirebaseServices;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.Map;

@Slf4j
@Service
@ConditionalOnProperty(name = "firebase.enabled", havingValue = "false", matchIfMissing = true)
public class NoOpFirebaseServicesImpl implements IFirebaseServices {

    @Override
    public void sendNotification(String token, Map<String, String> data) {
        log.warn("Firebase is DISABLED. Skipping sendNotification to token={}", token);
    }

    @Override
    public void sendNotification(String token, String title, String body, Map<String, String> data) {
        log.warn("Firebase is DISABLED. Skipping sendNotification to token={}, title={}", token, title);
    }

    @Override
    public void sendNotificationToAccount(Account account, Map<String, String> data) {
        log.warn("Firebase is DISABLED. Skipping sendNotificationToAccount for account={}", account.getUserId());
    }
}
