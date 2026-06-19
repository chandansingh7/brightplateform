package com.brightsso.gate.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfiguration {

    @Bean
    OpenAPI brightPlateformOpenApi(@Value("${bright.plateform.issuer:http://localhost:8080}") String issuer) {
        return new OpenAPI()
                .info(new Info()
                        .title("BrightPlateform API")
                        .description("""
                                Self-hosted SSO and IAM platform (BrightGate).

                                **API groups**
                                - **OAuth2 / OIDC** — token issuance, userinfo, discovery, JWKS
                                - **SCIM 2.0** — user and group provisioning (`BRIGHTPLATEFORM_SCIM_BEARER_TOKEN`)
                                - **Internal / Ops** — password bootstrap, audit export for SIEM (`X-Admin-Api-Key`)
                                - **WebAuthn** — passkey registration and authentication
                                - **Health & Metrics** — liveness, readiness, Prometheus

                                **Developer portal (HTML):** `/portal/login`

                                Full guide: [docs/api-reference.md](https://github.com/brightsso/brightplateform/blob/main/docs/api-reference.md)
                                """)
                        .version("0.1.0")
                        .contact(new Contact().name("BrightPlateform").url("https://github.com/brightsso/brightplateform"))
                        .license(new License().name("TBD")))
                .servers(List.of(new Server().url(issuer).description("BrightGate issuer")))
                .components(new Components()
                        .addSecuritySchemes("bearerAuth", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("OAuth2 access token from `/oauth2/token`"))
                        .addSecuritySchemes("adminApiKey", new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.HEADER)
                                .name("X-Admin-Api-Key")
                                .description("Bootstrap / internal API key (`BRIGHTPLATEFORM_ADMIN_API_KEY`)"))
                        .addSecuritySchemes("scimBearer", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .description("SCIM provisioning token (`BRIGHTPLATEFORM_SCIM_BEARER_TOKEN`)")));
    }

    @Bean
    GroupedOpenApi oauthApi() {
        return GroupedOpenApi.builder()
                .group("oauth")
                .displayName("OAuth2 / OIDC")
                .pathsToMatch("/oauth2/**", "/userinfo", "/.well-known/**")
                .build();
    }

    @Bean
    GroupedOpenApi scimApi() {
        return GroupedOpenApi.builder()
                .group("scim")
                .displayName("SCIM 2.0")
                .pathsToMatch("/scim/**")
                .build();
    }

    @Bean
    GroupedOpenApi internalApi() {
        return GroupedOpenApi.builder()
                .group("internal")
                .displayName("Internal / Ops")
                .pathsToMatch("/internal/**", "/health", "/actuator/**")
                .build();
    }

    @Bean
    GroupedOpenApi webauthnApi() {
        return GroupedOpenApi.builder()
                .group("webauthn")
                .displayName("WebAuthn")
                .pathsToMatch("/webauthn/**")
                .build();
    }
}
