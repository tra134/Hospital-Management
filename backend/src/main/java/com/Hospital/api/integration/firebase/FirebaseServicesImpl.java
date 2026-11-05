package com.Hospital.api.integration.firebase;

import com.Hospital.api.integration.firebase.IFirebaseServices;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.Notification;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.entity.Device;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
@ConditionalOnProperty(name = "firebase.enabled", havingValue = "true")
public class FirebaseServicesImpl implements IFirebaseServices {

    private final FirebaseMessaging firebaseMessaging;

    public FirebaseServicesImpl(FirebaseMessaging firebaseMessaging) {
        this.firebaseMessaging = firebaseMessaging;
    }

    @Override
    public void sendNotification(String token, Map<String, String> data) throws FirebaseMessagingException {
        Message message = Message.builder()
                .setToken(token)
                .setNotification(Notification.builder().build())
                .putAllData(data)
                .build();

        firebaseMessaging.send(message);
    }

    @Override
    public void sendNotification(String token,
                                 String title,
                                 String body,
                                 Map<String, String> data) throws FirebaseMessagingException {

        Message message = Message.builder()
                .setToken(token)
                .setNotification(Notification.builder()
                        .setTitle(title)
                        .setBody(body)
                        .build())
                .putAllData(data)
                .build();

        firebaseMessaging.send(message);
    }

    @Override
    public void sendNotificationToAccount(Account account, Map<String, String> data) {
        List<Device> devices = account.getDevices();
        for (Device device : devices) {
            if (device.getFcmToken() == null || device.getFcmToken().isEmpty()) {
                continue;
            }
            try {
                sendNotification(device.getFcmToken(), data);
            } catch (FirebaseMessagingException e) {
                log.warn("Failed to send notification to device {} for account {}",
                        device.getDeviceId(), account.getUserId(), e);
            }
        }
    }
}