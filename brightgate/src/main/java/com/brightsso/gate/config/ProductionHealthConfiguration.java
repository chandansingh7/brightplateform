package com.brightsso.gate.config;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;

@Configuration
@ConditionalOnProperty(name = "bright.gate.redis-enabled", havingValue = "true")
public class ProductionHealthConfiguration {

    @Bean
    HealthIndicator redisHealthIndicator(RedisConnectionFactory connectionFactory) {
        return () -> {
            try {
                connectionFactory.getConnection().ping();
                return Health.up().withDetail("store", "redis").build();
            } catch (Exception ex) {
                return Health.down(ex).withDetail("store", "redis").build();
            }
        };
    }
}
