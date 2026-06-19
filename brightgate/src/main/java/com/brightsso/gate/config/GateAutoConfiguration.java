package com.brightsso.gate.config;

import com.brightsso.gate.scim.ScimProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties({GateProperties.class, ScimProperties.class})
public class GateAutoConfiguration {
}
