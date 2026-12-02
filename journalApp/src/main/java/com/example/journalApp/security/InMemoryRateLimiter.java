package com.example.journalApp.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class InMemoryRateLimiter {

    private static final int MAX_REQUESTS_PER_KEY = 100;
    private static final Duration MAX_WINDOW = Duration.ofDays(365);

    private final int maximumTrackedKeys;
    private final LinkedHashMap<String, Deque<Long>> requestTimes = new LinkedHashMap<>(16, 0.75f, true);

    public InMemoryRateLimiter(@Value("${app.rate-limit.max-tracked-keys:10000}") int maximumTrackedKeys) {
        if (maximumTrackedKeys < 1 || maximumTrackedKeys > 20_000) {
            throw new IllegalArgumentException("Rate limiter tracked-key capacity must be between 1 and 20000.");
        }
        this.maximumTrackedKeys = maximumTrackedKeys;
    }

    public synchronized boolean tryAcquire(String key, int maximumRequests, Duration window) {
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("Rate limiter key must not be blank.");
        }
        if (maximumRequests < 1 || maximumRequests > MAX_REQUESTS_PER_KEY) {
            throw new IllegalArgumentException("Rate limit must be between 1 and 100 requests.");
        }
        if (window == null || window.isNegative() || window.isZero() || window.compareTo(MAX_WINDOW) > 0) {
            throw new IllegalArgumentException("Rate limit window must be positive and no longer than 365 days.");
        }

        long now = System.nanoTime();
        long windowNanos = window.toNanos();
        Deque<Long> timestamps = requestTimes.get(key);
        if (timestamps == null) {
            if (requestTimes.size() >= maximumTrackedKeys) {
                Iterator<Map.Entry<String, Deque<Long>>> oldest = requestTimes.entrySet().iterator();
                oldest.next();
                oldest.remove();
            }
            timestamps = new ArrayDeque<>();
            requestTimes.put(key, timestamps);
        }

        while (!timestamps.isEmpty() && now - timestamps.peekFirst() >= windowNanos) {
            timestamps.removeFirst();
        }
        if (timestamps.size() >= maximumRequests) {
            return false;
        }

        timestamps.addLast(now);
        return true;
    }
}
