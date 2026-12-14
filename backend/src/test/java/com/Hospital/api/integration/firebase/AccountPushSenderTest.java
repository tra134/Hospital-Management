package com.Hospital.api.integration.firebase;

import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.entity.Device;
import com.google.firebase.messaging.FirebaseMessagingException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class AccountPushSenderTest {

    @Mock
    private IFirebaseServices firebaseServices;

    private static Device device(String token, boolean deleted) {
        Device device = new Device();
        device.setFcmToken(token);
        device.setDeleted(deleted);
        return device;
    }

    private static Account accountWith(Device... devices) {
        Account account = new Account();
        account.setDevices(List.of(devices));
        return account;
    }

    @Test
    @DisplayName("Nothing is sent while Firebase is off")
    void firebaseOff() {
        AccountPushSender sender = new AccountPushSender(firebaseServices, false);

        assertThat(sender.push(accountWith(device("tok", false)), "t", "b", Map.of())).isZero();
        verifyNoInteractions(firebaseServices);
    }

    @Test
    @DisplayName("An account that is missing, or has no device token, is skipped quietly")
    void noAccountOrToken() {
        AccountPushSender sender = new AccountPushSender(firebaseServices, true);

        assertThat(sender.push(null, "t", "b", Map.of())).isZero();
        assertThat(sender.push(accountWith(device(null, false), device(" ", false), device("x", true)),
                "t", "b", Map.of())).isZero();
        verifyNoInteractions(firebaseServices);
    }

    @Test
    @DisplayName("Every live device with a token gets the push")
    void sendsToEveryDevice() throws Exception {
        AccountPushSender sender = new AccountPushSender(firebaseServices, true);

        int sent = sender.push(accountWith(device("a", false), device("b", false)), "T", "B", Map.of("k", "v"));

        assertThat(sent).isEqualTo(2);
        verify(firebaseServices).sendNotification("a", "T", "B", Map.of("k", "v"));
        verify(firebaseServices).sendNotification("b", "T", "B", Map.of("k", "v"));
    }

    @Test
    @DisplayName("A device that fails is logged and the others still get the push")
    void oneDeviceFails() throws Exception {
        AccountPushSender sender = new AccountPushSender(firebaseServices, true);
        doThrow(mock(FirebaseMessagingException.class)).when(firebaseServices)
                .sendNotification(org.mockito.ArgumentMatchers.eq("bad"), any(), any(), any());

        int sent = sender.push(accountWith(device("bad", false), device("good", false)), "T", "B", Map.of());

        assertThat(sent).isEqualTo(1);
    }
}
