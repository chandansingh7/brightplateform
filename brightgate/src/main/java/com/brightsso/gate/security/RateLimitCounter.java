package com.brightsso.gate.security;

import java.time.Duration;

public interface RateLimitCounter {

    boolean tryConsume(String key, int maxRequests, Duration window);
}
