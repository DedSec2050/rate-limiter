
package com.eshopbox.limiter.implementation;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class FixedWindowRateLimiterTest {

    private final AtomicReference<FixedWindowRateLimiter> limiterReference =
        new AtomicReference<>();

    @Test
    void shouldAllowRequestsWithinLimit() {
        FixedWindowRateLimiter limiter = new FixedWindowRateLimiter(5);

        for (int i = 0; i < 5; i++) {
            assertTrue(limiter.allowRequest());
        }
    }

    @Test
    void shouldRejectRequestsWhenLimitIsReached() {
        FixedWindowRateLimiter limiter = new FixedWindowRateLimiter(3);

        for (int i = 0; i < 3; i++) {
            assertTrue(limiter.allowRequest());
        }

        assertFalse(limiter.allowRequest());
        assertFalse(limiter.allowRequest());
    }

    @Test
    void shouldResetCounterAfterWindowExpires() throws InterruptedException {
        FixedWindowRateLimiter limiter = new FixedWindowRateLimiter(2);

        assertTrue(limiter.allowRequest());
        assertTrue(limiter.allowRequest());
        assertFalse(limiter.allowRequest());

        Thread.sleep(1100);

        assertTrue(limiter.allowRequest());
        assertTrue(limiter.allowRequest());
        assertFalse(limiter.allowRequest());
    }

    @Test
    void shouldRejectAllRequestsWhenLimitIsZero() {
        FixedWindowRateLimiter limiter = new FixedWindowRateLimiter(0);

        assertFalse(limiter.allowRequest());
        assertFalse(limiter.allowRequest());
    }

    @Test
    void shouldRejectNegativeLimit() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new FixedWindowRateLimiter(-1)
        );
    }

    @Test
    void shouldNotExceedLimitUnderConcurrentRequests() throws Exception {

        int threadCount = 20;
        int requestLimit = 5;

        limiterReference.set(new FixedWindowRateLimiter(requestLimit));

        ExecutorService executor =
                Executors.newFixedThreadPool(threadCount);

        CountDownLatch readyLatch =
                new CountDownLatch(threadCount);

        CountDownLatch startLatch =
                new CountDownLatch(1);

        AtomicInteger allowedRequests = new AtomicInteger(0);

        try {
            List<Future<?>> futures = new ArrayList<>();

            for (int i = 0; i < threadCount; i++) {

                futures.add(executor.submit(() -> {

                    readyLatch.countDown();
                    

                    startLatch.await();

                    FixedWindowRateLimiter limiter = limiterReference.get();

                    if (limiter.allowRequest()) {
                        allowedRequests.incrementAndGet();
                    }

                    return null;
                }));
            }

            assertTrue(
                    readyLatch.await(5, TimeUnit.SECONDS),
                    "Threads did not become ready in time"
            );

            startLatch.countDown();

            for (Future<?> future : futures) {
                future.get(5, TimeUnit.SECONDS);
            }

            assertEquals(requestLimit, allowedRequests.get());

        } finally {
            startLatch.countDown();
            executor.shutdownNow();
        }
    }
}
