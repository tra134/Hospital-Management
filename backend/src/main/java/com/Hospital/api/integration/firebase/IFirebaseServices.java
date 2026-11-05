package com.Hospital.api.integration.firebase;

import com.google.firebase.messaging.FirebaseMessagingException;
import com.Hospital.api.modules.account.entity.Account;

import java.util.Map;

public interface IFirebaseServices {

    /**
     * Sends a data-only notification; title/body are expected to be present
     * inside {@code data} under whatever keys the implementation expects.
     */
    void sendNotification(String token, Map<String, String> data) throws FirebaseMessagingException;

    void sendNotification(String token, String title, String body, Map<String, String> data) throws FirebaseMessagingException;

    /**
     * Sends a notification to the given account's registered device(s).
     * Note: does not declare FirebaseMessagingException — confirm whether
     * send failures are being swallowed internally rather than surfaced.
     */
    void sendNotificationToAccount(Account account, Map<String, String> data);
}