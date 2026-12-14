package com.Hospital.api.modules.account.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * Remembers for a few seconds that a token id still belongs to an active device, so the JWT filter
 * does not query the database on every request. Only "still authorized" answers are kept, and
 * logout removes the entry at once. The cache is per instance, so a logout done on another
 * instance takes effect here after at most the TTL.
 */
@Component
public class DeviceAuthorizationCache {

    private final ConcurrentHashMap<String, Long> expiryByTokenId = new ConcurrentHashMap<>();
    private final long ttlNanos;
    private final int maxSize;
    private final LongSupplier nanoClock;

    @Autowired
    public DeviceAuthorizationCache(
            @Value("${security.device-cache.ttl-ms:5000}") long ttlMs,
            @Value("${security.device-cache.max-size:10000}") int maxSize
    ) {
        this(ttlMs, maxSize, System::nanoTime);
    }

    DeviceAuthorizationCache(long ttlMs, int maxSize, LongSupplier nanoClock) {
        this.ttlNanos = ttlMs * 1_000_000L;
        this.maxSize = maxSize;
        this.nanoClock = nanoClock;
    }

    /** True only when the token id was confirmed authorized less than the TTL ago. */
    public boolean isAuthorized(String tokenId) {
        if (ttlNanos <= 0 || tokenId == null) {
            return false;
        }
        Long expiresAt = expiryByTokenId.get(tokenId);
        if (expiresAt == null) {
            return false;
        }
        if (nanoClock.getAsLong() - expiresAt >= 0) {
            expiryByTokenId.remove(tokenId, expiresAt);
            return false;
        }
        return true;
    }

    public void markAuthorized(String tokenId) {
        if (ttlNanos <= 0 || tokenId == null) {
            return;
        }
        long now = nanoClock.getAsLong();
        if (expiryByTokenId.size() >= maxSize) {
            expiryByTokenId.values().removeIf(expiresAt -> now - expiresAt >= 0);
            if (expiryByTokenId.size() >= maxSize) {
                expiryByTokenId.clear();
            }
        }
        expiryByTokenId.put(tokenId, now + ttlNanos);
    }

    public void evict(String tokenId) {
        if (tokenId != null) {
            expiryByTokenId.remove(tokenId);
        }
    }

    int size() {
        return expiryByTokenId.size();
    }
}
