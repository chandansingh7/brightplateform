package com.brightsso.gate.security;

import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
public class RateLimitService {

    private final RateLimitCounter counter;

    public RateLimitService(RateLimitCounter counter) {
        this.counter = counter;
    }

    public boolean tryConsume(String key, int maxRequests, Duration window) {
        return counter.tryConsume(key, maxRequests, window);
    }
}
