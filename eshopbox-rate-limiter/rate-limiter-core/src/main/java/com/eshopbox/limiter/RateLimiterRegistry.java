package com.eshopbox.limiter;

import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public class RateLimiterRegistry {

    private final ConcurrentMap<String, RateLimiter> limiters =
            new ConcurrentHashMap<>();

    public void register(String channel, RateLimiter limiter) {

        if (channel == null || channel.isBlank()) {
            throw new IllegalArgumentException(
                    "Channel name cannot be null or blank"
            );
        }

        Objects.requireNonNull(limiter, "RateLimiter cannot be null");

        RateLimiter existing = limiters.putIfAbsent(channel, limiter);

        if (existing != null) {
            throw new IllegalStateException(
                    "Rate limiter already registered for channel: " + channel
            );
        }
    }

    public RateLimiter getLimiter(String channel) {

        if (channel == null || channel.isBlank()) {
            throw new IllegalArgumentException(
                    "Channel name cannot be null or blank"
            );
        }

        RateLimiter limiter = limiters.get(channel);

        if (limiter == null) {
            throw new IllegalArgumentException(
                    "No rate limiter registered for channel: " + channel
            );
        }

        return limiter;
    }
}
