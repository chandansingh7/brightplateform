package com.brightsso.identity.service;

import com.brightsso.identity.domain.ClientApplication;
import com.brightsso.identity.domain.Tenant;
import com.brightsso.identity.exception.ClientNotFoundException;
import com.brightsso.identity.exception.InvalidClientException;
import com.brightsso.identity.exception.TenantNotFoundException;
import com.brightsso.identity.repository.ClientApplicationRepository;
import com.brightsso.identity.repository.TenantRepository;
import com.brightsso.identity.security.ClientPublicKeyValidator;
import com.brightsso.identity.security.ClientSecretService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ClientApplicationService {

    private static final Set<String> STANDARD_SCOPES = ApiScopeService.STANDARD_SCOPES;

    private final ClientApplicationRepository clientApplicationRepository;
    private final TenantRepository tenantRepository;
    private final ClientSecretService clientSecretService;
    private final ApiScopeService apiScopeService;
    private final SecureRandom secureRandom = new SecureRandom();

    public ClientApplicationService(
            ClientApplicationRepository clientApplicationRepository,
            TenantRepository tenantRepository,
            ClientSecretService clientSecretService,
            ApiScopeService apiScopeService
    ) {
        this.clientApplicationRepository = clientApplicationRepository;
        this.tenantRepository = tenantRepository;
        this.clientSecretService = clientSecretService;
        this.apiScopeService = apiScopeService;
    }

    @Transactional(readOnly = true)
    public List<ClientApplication> listByTenant(UUID tenantId) {
        return clientApplicationRepository.findAllByTenantIdOrderByNameAsc(tenantId);
    }

    @Transactional(readOnly = true)
    public ClientApplication getById(UUID id) {
        return clientApplicationRepository.findById(id)
                .orElseThrow(() -> ClientNotFoundException.byId(id));
    }

    @Transactional(readOnly = true)
    public ClientApplication getByIdAndTenant(UUID id, UUID tenantId) {
        return clientApplicationRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> ClientNotFoundException.byId(id));
    }

    @Transactional
    public ClientRegistrationResult registerClient(RegisterClientCommand command) {
        Tenant tenant = tenantRepository.findById(command.tenantId())
                .orElseThrow(() -> new TenantNotFoundException(command.tenantId()));

        String name = requireNonBlank(command.name(), "Application name is required");
        Set<String> redirectUris = normalizeRedirectUris(command.redirectUris());
        Set<String> scopes = normalizeScopes(tenant.getId(), command.scopes());

        String clientId = generateUniqueClientId(name);
        ClientApplication client = new ClientApplication(clientId, name);
        client.setTenant(tenant);
        client.replaceRedirectUris(redirectUris);
        client.replaceScopes(scopes);

        String plainSecret = null;
        if (command.confidential()) {
            client.setConfidential(true);
            client.setPkceRequired(false);
            plainSecret = clientSecretService.generatePlainSecret();
            client.setClientSecretHash(clientSecretService.hash(plainSecret));
        } else {
            client.setConfidential(false);
            client.setPkceRequired(true);
            client.setClientSecretHash(null);
        }

        applyPublicKey(client, command.clientPublicKeyPem(), false);

        ClientApplication saved = clientApplicationRepository.save(client);
        return new ClientRegistrationResult(saved, plainSecret);
    }

    @Transactional
    public ClientApplication updateClient(UUID id, UUID tenantId, UpdateClientCommand command) {
        ClientApplication client = getByIdAndTenant(id, tenantId);

        client.setName(requireNonBlank(command.name(), "Application name is required"));
        client.replaceRedirectUris(normalizeRedirectUris(command.redirectUris()));
        client.replaceScopes(normalizeScopes(client.getTenant().getId(), command.scopes()));
        client.setEnabled(command.enabled());
        applyPublicKey(client, command.clientPublicKeyPem(), command.clearPublicKey());

        return clientApplicationRepository.save(client);
    }

    @Transactional
    public ClientRegistrationResult regenerateSecret(UUID id, UUID tenantId) {
        ClientApplication client = getByIdAndTenant(id, tenantId);
        if (!client.isConfidential()) {
            throw new InvalidClientException("Cannot regenerate secret for a public client");
        }

        String plainSecret = clientSecretService.generatePlainSecret();
        client.setClientSecretHash(clientSecretService.hash(plainSecret));
        ClientApplication saved = clientApplicationRepository.save(client);
        return new ClientRegistrationResult(saved, plainSecret);
    }

    @Transactional(readOnly = true)
    public ClientApplication requireEnabledClient(String clientId) {
        ClientApplication client = clientApplicationRepository.findByClientId(clientId)
                .orElseThrow(() -> new ClientNotFoundException(clientId));
        if (!client.isEnabled()) {
            throw new InvalidClientException("Client is disabled: " + clientId);
        }
        return client;
    }

    public void validateRedirectUri(ClientApplication client, String redirectUri) {
        if (redirectUri == null || redirectUri.isBlank()) {
            throw new InvalidClientException("redirect_uri is required");
        }
        if (!client.getRedirectUris().contains(redirectUri)) {
            throw new InvalidClientException("redirect_uri is not registered for this client");
        }
    }

    public Set<String> resolveAuthorizedScopes(ClientApplication client, String requestedScope) {
        if (requestedScope == null || requestedScope.isBlank()) {
            throw new InvalidClientException("scope is required");
        }

        Set<String> requestedScopes = Arrays.stream(requestedScope.trim().split("\\s+"))
                .filter(scope -> !scope.isBlank())
                .collect(Collectors.toCollection(LinkedHashSet::new));

        if (requestedScopes.isEmpty()) {
            throw new InvalidClientException("scope is required");
        }

        if (!requestedScopes.contains("openid")) {
            throw new InvalidClientException("scope must include openid");
        }

        for (String scope : requestedScopes) {
            if (!client.getScopes().contains(scope)) {
                throw new InvalidClientException("scope is not allowed for this client: " + scope);
            }
        }

        return requestedScopes;
    }

    public void requirePkce(ClientApplication client, String codeChallenge, String codeChallengeMethod) {
        if (!client.isPkceRequired()) {
            return;
        }
        if (codeChallenge == null || codeChallenge.isBlank()) {
            throw new InvalidClientException("code_challenge is required");
        }
        if (!"S256".equals(codeChallengeMethod)) {
            throw new InvalidClientException("Only S256 code_challenge_method is supported");
        }
    }

    public void requireClientSecret(ClientApplication client, String clientSecret) {
        if (!client.isConfidential()) {
            return;
        }
        if (clientSecret == null || clientSecret.isBlank()) {
            throw new InvalidClientException("client_secret is required");
        }
        if (!clientSecretService.matches(clientSecret, client.getClientSecretHash())) {
            throw new InvalidClientException("Invalid client credentials");
        }
    }

    private String generateUniqueClientId(String name) {
        String base = slugify(name);
        if (base.isBlank()) {
            base = "app";
        }

        String candidate = base;
        int suffix = 0;
        while (clientApplicationRepository.existsByClientId(candidate)) {
            suffix++;
            candidate = base + "-" + randomSuffix();
            if (suffix > 20) {
                throw new InvalidClientException("Unable to generate a unique client_id");
            }
        }
        return candidate;
    }

    private String slugify(String name) {
        return name.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
    }

    private String randomSuffix() {
        return Integer.toHexString(secureRandom.nextInt(0x10000));
    }

    private static Set<String> normalizeRedirectUris(Set<String> redirectUris) {
        if (redirectUris == null || redirectUris.isEmpty()) {
            throw new InvalidClientException("At least one redirect URI is required");
        }

        Set<String> normalized = redirectUris.stream()
                .map(String::trim)
                .filter(uri -> !uri.isBlank())
                .collect(Collectors.toCollection(LinkedHashSet::new));

        if (normalized.isEmpty()) {
            throw new InvalidClientException("At least one redirect URI is required");
        }

        for (String uri : normalized) {
            if (!uri.startsWith("http://") && !uri.startsWith("https://")) {
                throw new InvalidClientException("Redirect URI must use http or https: " + uri);
            }
        }

        return normalized;
    }

    private Set<String> normalizeScopes(UUID tenantId, Set<String> scopes) {
        if (scopes == null || scopes.isEmpty()) {
            throw new InvalidClientException("At least one scope is required");
        }

        Set<String> normalized = scopes.stream()
                .map(scope -> scope.trim().toLowerCase(Locale.ROOT))
                .filter(scope -> !scope.isBlank())
                .collect(Collectors.toCollection(LinkedHashSet::new));

        if (!normalized.contains("openid")) {
            throw new InvalidClientException("scope must include openid");
        }

        for (String scope : normalized) {
            if (!apiScopeService.isScopeAllowedForTenant(tenantId, scope)) {
                throw new InvalidClientException("Scope is not supported for this tenant: " + scope);
            }
        }

        return normalized;
    }

    private static String requireNonBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new InvalidClientException(message);
        }
        return value.trim();
    }

    private static void applyPublicKey(ClientApplication client, String clientPublicKeyPem, boolean clearPublicKey) {
        if (clearPublicKey) {
            client.setClientPublicKeyPem(null);
            return;
        }
        String normalized = ClientPublicKeyValidator.normalizeAndValidate(clientPublicKeyPem);
        if (normalized != null) {
            if (!client.isConfidential()) {
                throw new InvalidClientException("Client public key is only supported for confidential clients");
            }
            client.setClientPublicKeyPem(normalized);
        }
    }
}
