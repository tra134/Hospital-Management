package com.Hospital.api.modules.account.service;

import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.entity.Device;
import com.Hospital.api.modules.account.repository.DeviceRepository;
import com.Hospital.api.modules.account.service.impl.DeviceAuthorizationCache;
import com.Hospital.api.modules.account.service.impl.DeviceServicesImpl;
import com.Hospital.api.security.JwtTokenProvider;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeviceAuthorizationCacheTest {

    @Mock
    private DeviceRepository deviceRepository;
    @Mock
    private JwtTokenProvider tokenProvider;

    private final DeviceAuthorizationCache cache = new DeviceAuthorizationCache(5000, 100);

    private DeviceServicesImpl service() {
        return new DeviceServicesImpl(deviceRepository, tokenProvider, cache);
    }

    private Device device(String tokenId) {
        Device device = new Device();
        device.setJwtTokenId(tokenId);
        return device;
    }

    @Test
    @DisplayName("The second check of the same token does not query the database")
    void secondCheckIsServedFromCache() {
        when(deviceRepository.findByJwtTokenId("t1")).thenReturn(Optional.of(device("t1")));
        DeviceServicesImpl service = service();

        assertThat(service.checkAuthorizationDevice("t1")).isTrue();
        assertThat(service.checkAuthorizationDevice("t1")).isTrue();

        verify(deviceRepository, times(1)).findByJwtTokenId("t1");
    }

    @Test
    @DisplayName("A token that is not authorized is never cached")
    void rejectedTokenIsNotCached() {
        when(deviceRepository.findByJwtTokenId("t1")).thenReturn(Optional.empty());
        DeviceServicesImpl service = service();

        assertThat(service.checkAuthorizationDevice("t1")).isFalse();
        assertThat(service.checkAuthorizationDevice("t1")).isFalse();

        verify(deviceRepository, times(2)).findByJwtTokenId("t1");
    }

    @Test
    @DisplayName("Logout takes effect at once on this instance")
    void logoutEvictsEntry() {
        Device device = device("t1");
        when(deviceRepository.findByJwtTokenId("t1")).thenReturn(Optional.of(device));
        DeviceServicesImpl service = service();
        assertThat(service.checkAuthorizationDevice("t1")).isTrue();

        service.deleteDeviceJwtToken("t1");
        when(deviceRepository.findByJwtTokenId("t1")).thenReturn(Optional.empty());

        assertThat(service.checkAuthorizationDevice("t1")).isFalse();
    }

    @Test
    @DisplayName("Remote logout evicts the logged-out token")
    void remoteLogoutEvictsEntry() {
        Account account = new Account();
        Device device = device("t2");
        when(deviceRepository.findByJwtTokenId("t2")).thenReturn(Optional.of(device));
        when(deviceRepository.findByAccountAndJwtTokenId(account, "t2")).thenReturn(Optional.of(device));
        DeviceServicesImpl service = service();
        service.checkAuthorizationDevice("t2");

        service.remoteLogout(account, "t2");

        assertThat(cache.isAuthorized("t2")).isFalse();
    }

    @Test
    @DisplayName("Remote logout of all other devices evicts each of them but keeps the current one")
    void remoteLogoutAllEvictsOthers() {
        Account account = new Account();
        cache.markAuthorized("current");
        cache.markAuthorized("other1");
        cache.markAuthorized("other2");
        when(deviceRepository.findOtherDevices(account, "current"))
                .thenReturn(List.of(device("other1"), device("other2")));

        service().remoteLogoutAll(account, "current");

        assertThat(cache.isAuthorized("other1")).isFalse();
        assertThat(cache.isAuthorized("other2")).isFalse();
        assertThat(cache.isAuthorized("current")).isTrue();
    }

    @Test
    @DisplayName("A zero TTL turns the cache off")
    void zeroTtlDisablesCache() {
        DeviceAuthorizationCache off = new DeviceAuthorizationCache(0, 100);
        off.markAuthorized("t1");

        assertThat(off.isAuthorized("t1")).isFalse();
        verify(deviceRepository, never()).findByJwtTokenId("t1");
    }
}
