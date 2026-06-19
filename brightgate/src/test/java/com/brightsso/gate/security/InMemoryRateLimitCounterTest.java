package com.brightsso.gate.security;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryRateLimitCounterTest {

    @Test
    void tryConsumeAllowsRequestsWithinLimit() {
        Clock clock = Clock.fixed(Instant.parse("2026-06-18T12:00:00Z"), ZoneOffset.UTC);
        InMemoryRateLimitCounter counter = new InMemoryRateLimitCounter(clock);
        RateLimitService service = new RateLimitService(counter);

        assertTrue(service.tryConsume("login:127.0.0.1", 2, Duration.ofMinutes(1)));
        assertTrue(service.tryConsume("login:127.0.0.1", 2, Duration.ofMinutes(1)));
        assertFalse(service.tryConsume("login:127.0.0.1", 2, Duration.ofMinutes(1)));
    }
}
