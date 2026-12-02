package com.example.journalApp.security;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryRateLimiterTest {

    @Test
    void allowsOnlyConfiguredRequestsWithinWindow() {
        InMemoryRateLimiter limiter = new InMemoryRateLimiter(10);

        assertThat(limiter.tryAcquire("user-a", 2, Duration.ofHours(1))).isTrue();
        assertThat(limiter.tryAcquire("user-a", 2, Duration.ofHours(1))).isTrue();
        assertThat(limiter.tryAcquire("user-a", 2, Duration.ofHours(1))).isFalse();
    }

    @Test
    void evictsOldestKeysWhenCapacityIsReached() {
        InMemoryRateLimiter limiter = new InMemoryRateLimiter(1);

        assertThat(limiter.tryAcquire("ip-a", 1, Duration.ofHours(1))).isTrue();
        assertThat(limiter.tryAcquire("ip-b", 1, Duration.ofHours(1))).isTrue();
        assertThat(limiter.tryAcquire("ip-a", 1, Duration.ofHours(1))).isTrue();
    }
}
