package com.brightsso.gate.oauth;

import com.brightsso.auth.credential.CredentialService;
import com.brightsso.auth.oauth.PkceSupport;
import com.brightsso.identity.DefaultTenant;
import com.brightsso.identity.domain.ClientApplication;
import com.brightsso.identity.domain.Tenant;
import com.brightsso.identity.domain.User;
import com.brightsso.identity.repository.ClientApplicationRepository;
import com.brightsso.identity.repository.TenantRepository;
import com.brightsso.identity.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:oauth-flow;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "bright.plateform.jwt-secret=test-jwt-secret-with-at-least-32-characters-long",
        "bright.plateform.mfa-encryption-key=test-mfa-encryption-key-with-32-bytes-min!!",
        "bright.plateform.issuer=http://localhost:8080",
        "bright.gate.redis-enabled=false"
})
class OAuth2AuthorizationFlowIT {

    private static final String CLIENT_ID = "brightstatus-local";
    private static final String REDIRECT_URI = "http://localhost:8081/login/oauth2/code/brightstatus";
    private static final String CODE_VERIFIER = "dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk";
    private static final String CODE_CHALLENGE = PkceSupport.createS256Challenge(CODE_VERIFIER);
    private static final String STATE = "test-state-123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ClientApplicationRepository clientApplicationRepository;

    @Autowired
    private CredentialService credentialService;

    @BeforeEach
    void seedData() {
        if (tenantRepository.findById(DefaultTenant.ID).isEmpty()) {
            jdbcTemplate.update("""
                    INSERT INTO tenants (id, name, slug, active, created_at, updated_at, version)
                    VALUES (?, 'Default Tenant', 'default', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0)
                    """, DefaultTenant.ID);
        }

        Tenant tenant = tenantRepository.findById(DefaultTenant.ID).orElseThrow();

        if (clientApplicationRepository.findByClientId(CLIENT_ID).isEmpty()) {
            ClientApplication client = new ClientApplication(CLIENT_ID, "BrightStatus (local dev)");
            client.setTenant(tenant);
            client.addRedirectUri(REDIRECT_URI);
            client.addScope("openid");
            client.addScope("profile");
            client.addScope("email");
            org.springframework.test.util.ReflectionTestUtils.setField(client, "confidential", false);
            clientApplicationRepository.save(client);
        }

        if (userRepository.findByTenantIdAndEmail(DefaultTenant.ID, "user@example.com").isEmpty()) {
            User user = new User(tenant, "user@example.com", "Test User");
            userRepository.save(user);
            credentialService.setPassword(user.getId(), "password123");
        }
    }

    @Test
    void loginPageUsesApplicationTemplate() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Sign in to BrightGate")))
                .andExpect(content().string(not(containsString("Login with SAML 2.0"))));
    }

    @Test
    void discoveryDocumentIsPublished() throws Exception {
        mockMvc.perform(get("/.well-known/openid-configuration"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.issuer").value("http://localhost:8080"))
                .andExpect(jsonPath("$.authorization_endpoint").value("http://localhost:8080/oauth2/authorize"))
                .andExpect(jsonPath("$.token_endpoint").value("http://localhost:8080/oauth2/token"));
    }

    @Test
    void authorizationCodeFlowCompletesThroughTokenAndUserInfo() throws Exception {
        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(get("/oauth2/authorize")
                        .queryParam("response_type", "code")
                        .queryParam("client_id", CLIENT_ID)
                        .queryParam("redirect_uri", REDIRECT_URI)
                        .queryParam("scope", "openid profile email")
                        .queryParam("state", STATE)
                        .queryParam("code_challenge", CODE_CHALLENGE)
                        .queryParam("code_challenge_method", "S256")
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", "/login"));

        mockMvc.perform(post("/login")
                        .param("email", "user@example.com")
                        .param("password", "password123")
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", containsString("/oauth2/authorize")));

        mockMvc.perform(get("/oauth2/authorize")
                        .queryParam("response_type", "code")
                        .queryParam("client_id", CLIENT_ID)
                        .queryParam("redirect_uri", REDIRECT_URI)
                        .queryParam("scope", "openid profile email")
                        .queryParam("state", STATE)
                        .queryParam("code_challenge", CODE_CHALLENGE)
                        .queryParam("code_challenge_method", "S256")
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", "/oauth2/consent"));

        mockMvc.perform(post("/oauth2/consent")
                        .param("decision", "approve")
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", containsString("/oauth2/authorize")));

        MvcResult authorizeResult = mockMvc.perform(get("/oauth2/authorize")
                        .queryParam("response_type", "code")
                        .queryParam("client_id", CLIENT_ID)
                        .queryParam("redirect_uri", REDIRECT_URI)
                        .queryParam("scope", "openid profile email")
                        .queryParam("state", STATE)
                        .queryParam("code_challenge", CODE_CHALLENGE)
                        .queryParam("code_challenge_method", "S256")
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        String redirectedUrl = authorizeResult.getResponse().getRedirectedUrl();
        URI callbackUri = URI.create(redirectedUrl);
        MultiValueMap<String, String> callbackParams = UriComponentsBuilder.fromUri(callbackUri).build().getQueryParams();
        String authorizationCode = callbackParams.getFirst("code");

        org.junit.jupiter.api.Assertions.assertEquals(STATE, callbackParams.getFirst("state"));
        org.junit.jupiter.api.Assertions.assertNotNull(authorizationCode);

        MultiValueMap<String, String> tokenRequest = new LinkedMultiValueMap<>();
        tokenRequest.add("grant_type", "authorization_code");
        tokenRequest.add("code", authorizationCode);
        tokenRequest.add("redirect_uri", REDIRECT_URI);
        tokenRequest.add("client_id", CLIENT_ID);
        tokenRequest.add("code_verifier", CODE_VERIFIER);

        MvcResult tokenResult = mockMvc.perform(post("/oauth2/token")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .params(tokenRequest))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.access_token", notNullValue()))
                .andExpect(jsonPath("$.refresh_token", notNullValue()))
                .andExpect(jsonPath("$.id_token", notNullValue()))
                .andExpect(jsonPath("$.token_type").value("Bearer"))
                .andReturn();

        String accessToken = com.jayway.jsonpath.JsonPath.read(
                tokenResult.getResponse().getContentAsString(),
                "$.access_token"
        );

        mockMvc.perform(get("/userinfo").header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("user@example.com"))
                .andExpect(jsonPath("$.name").value("Test User"));
    }
}
