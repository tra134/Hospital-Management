package com.Hospital.api.integration.firebase;

import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.entity.Device;
import com.google.firebase.messaging.FirebaseMessagingException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Best-effort push to every device of an account. Does nothing when Firebase is off or the
 * account has no device token, so callers can store the message first and treat the push as a bonus.
 */
@Slf4j
@Component
public class AccountPushSender {
    private final IFirebaseServices firebaseServices;
    private final boolean firebaseEnabled;

    public AccountPushSender(IFirebaseServices firebaseServices,
                             @Value("${firebase.enabled:false}") boolean firebaseEnabled) {
        this.firebaseServices = firebaseServices;
        this.firebaseEnabled = firebaseEnabled;
    }

    /** @return how many devices the push was handed to Firebase for */
    public int push(Account account, String title, String body, Map<String, String> data) {
        if (!firebaseEnabled || account == null || account.getDevices() == null) {
            return 0;
        }
        int sent = 0;
        for (Device device : account.getDevices()) {
            String token = device.getFcmToken();
            if (device.isDeleted() || token == null || token.isBlank()) {
                continue;
            }
            try {
                firebaseServices.sendNotification(token, title, body, data);
                sent++;
            } catch (FirebaseMessagingException e) {
                log.warn("Push to device {} failed: {}", device.getDeviceId(), e.getMessage());
            }
        }
        return sent;
    }
}
