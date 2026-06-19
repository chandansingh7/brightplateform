package com.brightsso.gate.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:openapi;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "bright.plateform.jwt-secret=test-jwt-secret-with-at-least-32-characters-long",
        "bright.plateform.mfa-encryption-key=test-mfa-encryption-key-with-32-bytes-min!!",
        "bright.plateform.issuer=http://localhost:8080",
        "bright.gate.redis-enabled=false"
})
class OpenApiDocumentationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void swaggerUiIsAvailable() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("swagger-ui")));
    }

    @Test
    void docsRedirectPointsToSwaggerUi() throws Exception {
        mockMvc.perform(get("/docs"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/swagger-ui/index.html"));
    }

    @Test
    void openApiDocsIncludeBrightPlateformTitle() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("BrightPlateform API"))
                .andExpect(jsonPath("$.paths['/oauth2/token']").exists());
    }

    @Test
    void groupedOAuthSpecIsAvailable() throws Exception {
        mockMvc.perform(get("/v3/api-docs/oauth"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/userinfo']").exists());
    }
}
