package com.eshopbox.demo.service;

import org.springframework.stereotype.Service;

import com.eshopbox.limiter.RateLimiter;
import com.eshopbox.limiter.RateLimiterRegistry;

@Service
public class InventorySyncService {

    private final RateLimiterRegistry rateLimiterRegistry;

    public InventorySyncService(RateLimiterRegistry rateLimiterRegistry) {
        this.rateLimiterRegistry = rateLimiterRegistry;
    }

    public boolean allowInventorySync(String channel) {

        RateLimiter limiter =
                rateLimiterRegistry.getLimiter(channel);

        return limiter.allowRequest();
    }
}
