package com.brightsso.auth.federation;

import com.brightsso.auth.config.AuthProperties;
import com.brightsso.auth.exception.InvalidCredentialsException;
import com.brightsso.auth.token.TokenHasher;
import com.brightsso.identity.domain.IdentityProvider;
import com.brightsso.identity.domain.IdentityProviderType;
import com.brightsso.identity.domain.User;
import com.brightsso.identity.federation.OidcProviderConfig;
import com.brightsso.identity.service.ExternalIdentityProvisioningService;
import com.brightsso.identity.service.IdentityProviderService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class OidcBrokerService {

    private final IdentityProviderService identityProviderService;
    private final ExternalIdentityProvisioningService provisioningService;
    private final AuthProperties authProperties;
    private final RestClient restClient = RestClient.create();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public OidcBrokerService(
            IdentityProviderService identityProviderService,
            ExternalIdentityProvisioningService provisioningService,
            AuthProperties authProperties
    ) {
        this.identityProviderService = identityProviderService;
        this.provisioningService = provisioningService;
        this.authProperties = authProperties;
    }

    public URI beginLogin(UUID providerId, HttpSession session) {
        IdentityProvider provider = identityProviderService.getEnabledById(providerId);
        if (provider.getProviderType() != IdentityProviderType.OIDC) {
            throw new InvalidCredentialsException();
        }
        OidcProviderConfig config = identityProviderService.oidcConfig(provider);
        String state = TokenHasher.generateToken();
        session.setAttribute(ExternalLoginSession.PROVIDER_ID, providerId.toString());
        session.setAttribute(ExternalLoginSession.STATE, state);

        String redirectUri = callbackUrl(providerId);
        String authorizationUri = config.authorizationUri() != null && !config.authorizationUri().isBlank()
                ? config.authorizationUri()
                : config.issuer().replaceAll("/$", "") + "/oauth2/authorize";

        return UriComponentsBuilder.fromUriString(authorizationUri)
                .queryParam("response_type", "code")
                .queryParam("client_id", config.clientId())
                .queryParam("redirect_uri", redirectUri)
                .queryParam("scope", String.join(" ", config.scopes()))
                .queryParam("state", state)
                .build(true)
                .toUri();
    }

    public User finishLogin(UUID providerId, String code, String state, HttpSession session) {
        validateState(session, state);
        IdentityProvider provider = identityProviderService.getEnabledById(providerId);
        OidcProviderConfig config = identityProviderService.oidcConfig(provider);
        String redirectUri = callbackUrl(providerId);

        String tokenUri = config.tokenUri() != null && !config.tokenUri().isBlank()
                ? config.tokenUri()
                : config.issuer().replaceAll("/$", "") + "/oauth2/token";
        String clientSecret = resolveSecret(config.clientSecretEnv());

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "authorization_code");
        form.add("code", code);
        form.add("redirect_uri", redirectUri);
        form.add("client_id", config.clientId());
        form.add("client_secret", clientSecret);

        String tokenResponse = restClient.post()
                .uri(tokenUri)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(String.class);

        try {
            JsonNode tokenJson = objectMapper.readTree(tokenResponse);
            String accessToken = tokenJson.path("access_token").asText(null);
            if (accessToken == null) {
                throw new InvalidCredentialsException();
            }

            String userInfoUri = config.userInfoUri() != null && !config.userInfoUri().isBlank()
                    ? config.userInfoUri()
                    : config.issuer().replaceAll("/$", "") + "/userinfo";

            String userInfoResponse = restClient.get()
                    .uri(userInfoUri)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(String.class);

            JsonNode userInfo = objectMapper.readTree(userInfoResponse);
            String subject = userInfo.path("sub").asText(null);
            String email = firstNonBlank(
                    userInfo.path("email").asText(null),
                    userInfo.path("preferred_username").asText(null)
            );
            String displayName = firstNonBlank(
                    userInfo.path("name").asText(null),
                    email
            );
            if (subject == null || email == null) {
                throw new InvalidCredentialsException();
            }

            clearSession(session);
            return provisioningService.resolveExternalUser(provider, subject, email, displayName);
        } catch (Exception ex) {
            throw new InvalidCredentialsException();
        }
    }

    private String callbackUrl(UUID providerId) {
        return authProperties.getIssuer().resolve("/login/external/" + providerId + "/callback").toString();
    }

    private static void validateState(HttpSession session, String state) {
        Object expected = session.getAttribute(ExternalLoginSession.STATE);
        if (!(expected instanceof String expectedState) || !expectedState.equals(state)) {
            throw new InvalidCredentialsException();
        }
    }

    private static void clearSession(HttpSession session) {
        session.removeAttribute(ExternalLoginSession.PROVIDER_ID);
        session.removeAttribute(ExternalLoginSession.STATE);
    }

    private static String resolveSecret(String envName) {
        if (envName == null || envName.isBlank()) {
            throw new InvalidCredentialsException();
        }
        String value = System.getenv(envName);
        if (value == null || value.isBlank()) {
            throw new InvalidCredentialsException();
        }
        return value;
    }

    private static String firstNonBlank(String first, String second) {
        if (first != null && !first.isBlank()) {
            return first;
        }
        return second;
    }
}
