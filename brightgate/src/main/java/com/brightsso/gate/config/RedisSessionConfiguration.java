package com.brightsso.gate.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.session.data.redis.config.annotation.web.http.EnableRedisHttpSession;

@Configuration
@ConditionalOnProperty(name = "bright.gate.redis-enabled", havingValue = "true")
@EnableRedisHttpSession
public class RedisSessionConfiguration {

    @Bean
    org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory redisConnectionFactory(
            GateProperties gateProperties
    ) {
        return new org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory(
                gateProperties.getRedisHost(),
                gateProperties.getRedisPort()
        );
    }
}
