package com.Hospital.api.common.util;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;

class FixedWindowRateLimiterTest {

    private final AtomicLong now = new AtomicLong(1_000);
    private final FixedWindowRateLimiter limiter = new FixedWindowRateLimiter(2, 60_000, now::get);

    @Test
    void blocksTheCallOverTheLimit() {
        assertThat(limiter.tryAcquire("a")).isTrue();
        assertThat(limiter.tryAcquire("a")).isTrue();
        assertThat(limiter.tryAcquire("a")).isFalse();
    }

    @Test
    void keysAreCountedSeparately() {
        limiter.tryAcquire("a");
        limiter.tryAcquire("a");

        assertThat(limiter.tryAcquire("b")).isTrue();
    }

    @Test
    void allowsAgainWhenTheWindowHasPassed() {
        limiter.tryAcquire("a");
        limiter.tryAcquire("a");
        assertThat(limiter.tryAcquire("a")).isFalse();

        now.addAndGet(60_000);

        assertThat(limiter.tryAcquire("a")).isTrue();
    }
}
