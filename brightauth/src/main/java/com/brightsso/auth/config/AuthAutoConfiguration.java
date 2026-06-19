package com.brightsso.auth.config;

import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration
@ComponentScan(basePackages = "com.brightsso.auth")
@EnableConfigurationProperties({AuthProperties.class, com.brightsso.auth.email.MailProperties.class})
@EntityScan(basePackages = {"com.brightsso.auth.token", "com.brightsso.auth.oauth", "com.brightsso.auth.mfa", "com.brightsso.auth.webauthn"})
@EnableJpaRepositories(basePackages = {"com.brightsso.auth.token", "com.brightsso.auth.oauth", "com.brightsso.auth.mfa", "com.brightsso.auth.webauthn"})
public class AuthAutoConfiguration {
}
