package com.Hospital.api.modules.account.service.impl;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;

class DeviceAuthorizationCacheExpiryTest {

    private final AtomicLong nanos = new AtomicLong(0);

    private DeviceAuthorizationCache cache(long ttlMs, int max) {
        return new DeviceAuthorizationCache(ttlMs, max, nanos::get);
    }

    @Test
    void entryExpiresAfterTheTtl() {
        DeviceAuthorizationCache cache = cache(5000, 100);
        cache.markAuthorized("t1");

        nanos.set(4_999_000_000L);
        assertThat(cache.isAuthorized("t1")).isTrue();

        nanos.set(5_000_000_000L);
        assertThat(cache.isAuthorized("t1")).isFalse();
        assertThat(cache.size()).isZero();
    }

    @Test
    void sizeNeverPassesTheLimit() {
        DeviceAuthorizationCache cache = cache(5000, 3);
        for (int i = 0; i < 20; i++) {
            cache.markAuthorized("t" + i);
            assertThat(cache.size()).isLessThanOrEqualTo(3);
        }

        assertThat(cache.isAuthorized("t19")).isTrue();
    }

    @Test
    void expiredEntriesAreSweptBeforeTheCacheIsCleared() {
        DeviceAuthorizationCache cache = cache(5000, 2);
        cache.markAuthorized("old1");
        nanos.set(1_000_000_000L);
        cache.markAuthorized("live");
        nanos.set(5_500_000_000L);
        cache.markAuthorized("fresh");

        assertThat(cache.isAuthorized("live")).isTrue();
        assertThat(cache.isAuthorized("fresh")).isTrue();
        assertThat(cache.isAuthorized("old1")).isFalse();
    }
}
