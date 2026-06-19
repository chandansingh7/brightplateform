package com.brightsso.gate.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryRateLimitCounter implements RateLimitCounter {

    private final Map<String, Deque<Instant>> buckets = new ConcurrentHashMap<>();
    private final Clock clock;

    public InMemoryRateLimitCounter() {
        this(Clock.systemUTC());
    }

    InMemoryRateLimitCounter(Clock clock) {
        this.clock = clock;
    }

    @Override
    public boolean tryConsume(String key, int maxRequests, Duration window) {
        Instant now = clock.instant();
        Instant windowStart = now.minus(window);

        Deque<Instant> timestamps = buckets.computeIfAbsent(key, ignored -> new ArrayDeque<>());
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && timestamps.peekFirst().isBefore(windowStart)) {
                timestamps.removeFirst();
            }
            if (timestamps.size() >= maxRequests) {
                return false;
            }
            timestamps.addLast(now);
            return true;
        }
    }
}
