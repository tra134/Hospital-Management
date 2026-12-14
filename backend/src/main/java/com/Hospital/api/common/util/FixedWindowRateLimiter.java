package com.Hospital.api.common.util;

import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/** In-memory limit of N calls per key per time window. Per instance, which is enough to slow down enumeration. */
public class FixedWindowRateLimiter {

    private static final int MAX_KEYS = 10_000;

    private record Window(long startMs, int count) {
    }

    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();
    private final int maxCalls;
    private final long windowMs;
    private final LongSupplier clockMs;

    public FixedWindowRateLimiter(int maxCalls, long windowMs) {
        this(maxCalls, windowMs, System::currentTimeMillis);
    }

    public FixedWindowRateLimiter(int maxCalls, long windowMs, LongSupplier clockMs) {
        this.maxCalls = maxCalls;
        this.windowMs = windowMs;
        this.clockMs = clockMs;
    }

    /** Counts one call for the key and returns false when the key is over its limit. */
    public boolean tryAcquire(String key) {
        long now = clockMs.getAsLong();
        if (windows.size() >= MAX_KEYS) {
            windows.values().removeIf(window -> now - window.startMs() >= windowMs);
        }
        boolean[] allowed = {false};
        windows.compute(key, (k, window) -> {
            if (window == null || now - window.startMs() >= windowMs) {
                allowed[0] = true;
                return new Window(now, 1);
            }
            if (window.count() >= maxCalls) {
                return window;
            }
            allowed[0] = true;
            return new Window(window.startMs(), window.count() + 1);
        });
        return allowed[0];
    }
}
