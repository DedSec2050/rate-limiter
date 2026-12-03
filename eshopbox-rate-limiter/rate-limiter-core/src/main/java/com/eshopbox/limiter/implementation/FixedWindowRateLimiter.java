package com.eshopbox.limiter.implementation;

import com.eshopbox.limiter.RateLimiter;

public class FixedWindowRateLimiter implements RateLimiter {

    private static final long WINDOW_SIZE_NANOS = 1_000_000_000L;

    private final int limit;

    private long windowStartTime;
    private int requestCount;

    public FixedWindowRateLimiter(int limit) {

        if (limit < 0) {
            throw new IllegalArgumentException(
                    "Rate limit cannot be negative"
            );
        }

        this.limit = limit;
        this.windowStartTime = System.nanoTime();
        this.requestCount = 0;
    }

    @Override
    public synchronized boolean allowRequest() {

        long currentTime = System.nanoTime();

        if (currentTime - windowStartTime >= WINDOW_SIZE_NANOS) {
            windowStartTime = currentTime;
            requestCount = 0;
        }

        if (requestCount >= limit) {
            return false;
        }

        requestCount++;

        return true;
    }
}
