package com.brightsso.gate.config;

import com.brightsso.gate.federation.SamlFederationSuccessHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            SamlFederationSuccessHandler samlFederationSuccessHandler
    ) throws Exception {
        http
                .cors(cors -> {})
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/health",
                                "/docs",
                                "/api-docs",
                                "/swagger-ui/**",
                                "/v3/api-docs/**",
                                "/actuator/health",
                                "/actuator/health/**",
                                "/actuator/info",
                                "/actuator/metrics",
                                "/actuator/prometheus",
                                "/internal/**",
                                "/css/**",
                                "/js/**",
                                "/portal/portal.css",
                                "/portal/portal.js",
                                "/oauth2/authorize",
                                "/oauth2/consent",
                                "/oauth2/token",
                                "/oauth2/introspect",
                                "/oauth2/revoke",
                                "/oauth2/logout",
                                "/.well-known/**",
                                "/login",
                                "/login/**",
                                "/saml2/**",
                                "/webauthn/**",
                                "/portal/**",
                                "/admin/**",
                                "/scim/**"
                        ).permitAll()
                        .requestMatchers("/userinfo").permitAll()
                        .anyRequest().authenticated()
                )
                .saml2Login(saml2 -> saml2
                        // Use our LoginController page — avoid Spring Security's default SAML-only /login page.
                        .loginPage("/login")
                        .loginProcessingUrl("/login/saml2/sso/{registrationId}")
                        .successHandler(samlFederationSuccessHandler)
                        .failureUrl("/login?error=external_login_failed")
                );
        return http.build();
    }
}
