package com.Hospital.api.integration.firebase;

import com.Hospital.api.integration.firebase.IFirebaseServices;
import com.Hospital.api.modules.account.entity.Account;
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
