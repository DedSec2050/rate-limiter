package com.eshopbox.demo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.eshopbox.limiter.RateLimiterRegistry;
import com.eshopbox.limiter.implementation.FixedWindowRateLimiter;

@Configuration
public class RateLimiterConfig {

    @Bean
    public RateLimiterRegistry rateLimiterRegistry() {

        RateLimiterRegistry registry = new RateLimiterRegistry();

        registry.register("amazon", new FixedWindowRateLimiter(5));
        registry.register("flipkart", new FixedWindowRateLimiter(10));
        registry.register("shopify", new FixedWindowRateLimiter(8));

        return registry;
    }
}
