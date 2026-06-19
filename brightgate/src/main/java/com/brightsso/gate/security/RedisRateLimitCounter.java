package com.brightsso.gate.security;

import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

public class RedisRateLimitCounter implements RateLimitCounter {

    private static final String KEY_PREFIX = "brightgate:ratelimit:";

    private final StringRedisTemplate redisTemplate;

    public RedisRateLimitCounter(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public boolean tryConsume(String key, int maxRequests, Duration window) {
        String redisKey = KEY_PREFIX + key;
        Instant now = Instant.now();
        long windowStart = now.minus(window).toEpochMilli();

        redisTemplate.opsForZSet().removeRangeByScore(redisKey, 0, windowStart);
        Long currentCount = redisTemplate.opsForZSet().zCard(redisKey);
        if (currentCount != null && currentCount >= maxRequests) {
            return false;
        }

        redisTemplate.opsForZSet().add(redisKey, UUID.randomUUID().toString(), now.toEpochMilli());
        redisTemplate.expire(redisKey, window.plusSeconds(5));
        return true;
    }
}
