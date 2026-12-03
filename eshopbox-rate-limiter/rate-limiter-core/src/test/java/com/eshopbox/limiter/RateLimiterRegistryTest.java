
package com.eshopbox.limiter;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import com.eshopbox.limiter.implementation.FixedWindowRateLimiter;

class RateLimiterRegistryTest {

    @Test
    void shouldRegisterAndRetrieveLimiter() {

        RateLimiterRegistry registry = new RateLimiterRegistry();

        RateLimiter limiter = new FixedWindowRateLimiter(5);

        registry.register("amazon", limiter);

        assertSame(limiter, registry.getLimiter("amazon"));
    }

    @Test
    void shouldMaintainIndependentLimitersForDifferentChannels() {

        RateLimiterRegistry registry = new RateLimiterRegistry();

        RateLimiter amazon = new FixedWindowRateLimiter(2);
        RateLimiter flipkart = new FixedWindowRateLimiter(3);

        registry.register("amazon", amazon);
        registry.register("flipkart", flipkart);

        assertSame(amazon, registry.getLimiter("amazon"));
        assertSame(flipkart, registry.getLimiter("flipkart"));

        assertTrue(registry.getLimiter("amazon").allowRequest());
        assertTrue(registry.getLimiter("amazon").allowRequest());
        assertFalse(registry.getLimiter("amazon").allowRequest());

        assertTrue(registry.getLimiter("flipkart").allowRequest());
        assertTrue(registry.getLimiter("flipkart").allowRequest());
        assertTrue(registry.getLimiter("flipkart").allowRequest());
        assertFalse(registry.getLimiter("flipkart").allowRequest());
    }

    @Test
    void shouldRejectDuplicateChannelRegistration() {

        RateLimiterRegistry registry = new RateLimiterRegistry();

        registry.register("amazon", new FixedWindowRateLimiter(5));

        assertThrows(
                IllegalStateException.class,
                () -> registry.register(
                        "amazon",
                        new FixedWindowRateLimiter(10)
                )
        );
    }

    @Test
    void shouldRejectUnknownChannel() {

        RateLimiterRegistry registry = new RateLimiterRegistry();

        assertThrows(
                IllegalArgumentException.class,
                () -> registry.getLimiter("amazon")
        );
    }

    @Test
    void shouldRejectBlankChannelName() {

        RateLimiterRegistry registry = new RateLimiterRegistry();

        assertThrows(
                IllegalArgumentException.class,
                () -> registry.register(
                        " ",
                        new FixedWindowRateLimiter(5)
                )
        );
    }
}
