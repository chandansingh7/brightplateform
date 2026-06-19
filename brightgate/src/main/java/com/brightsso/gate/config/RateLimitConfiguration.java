package com.brightsso.gate.config;

import com.brightsso.gate.security.InMemoryRateLimitCounter;
import com.brightsso.gate.security.RateLimitCounter;
import com.brightsso.gate.security.RedisRateLimitCounter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;

@Configuration
public class RateLimitConfiguration {

    @Bean
    @ConditionalOnProperty(name = "bright.gate.redis-enabled", havingValue = "false", matchIfMissing = true)
    RateLimitCounter inMemoryRateLimitCounter() {
        return new InMemoryRateLimitCounter();
    }

    @Bean
    @ConditionalOnProperty(name = "bright.gate.redis-enabled", havingValue = "true")
    RateLimitCounter redisRateLimitCounter(StringRedisTemplate redisTemplate) {
        return new RedisRateLimitCounter(redisTemplate);
    }
}
