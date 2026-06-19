package com.brightsso.identity.service;

import com.brightsso.identity.domain.IdentityProvider;
import com.brightsso.identity.domain.Tenant;
import com.brightsso.identity.domain.User;
import com.brightsso.identity.domain.UserExternalIdentity;
import com.brightsso.identity.repository.UserExternalIdentityRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
public class ExternalIdentityProvisioningService {

    private final UserExternalIdentityRepository externalIdentityRepository;
    private final UserService userService;

    public ExternalIdentityProvisioningService(
            UserExternalIdentityRepository externalIdentityRepository,
            UserService userService
    ) {
        this.externalIdentityRepository = externalIdentityRepository;
        this.userService = userService;
    }

    @Transactional
    public User resolveExternalUser(
            IdentityProvider provider,
            String externalSubject,
            String email,
            String displayName
    ) {
        return externalIdentityRepository
                .findByIdentityProviderAndExternalSubject(provider, externalSubject)
                .map(UserExternalIdentity::getUser)
                .orElseGet(() -> linkOrCreateUser(provider, externalSubject, email, displayName));
    }

    private User linkOrCreateUser(
            IdentityProvider provider,
            String externalSubject,
            String email,
            String displayName
    ) {
        Tenant tenant = provider.getTenant();
        String normalizedEmail = UserService.normalizeEmail(email);
        User user = userService.findByTenantAndEmail(tenant.getId(), normalizedEmail)
                .orElseGet(() -> userService.createUser(new CreateUserCommand(
                        tenant.getId(),
                        normalizedEmail,
                        displayName != null && !displayName.isBlank() ? displayName : normalizedEmail,
                        Set.of()
                )));

        externalIdentityRepository.save(new UserExternalIdentity(user, provider, externalSubject));
        return user;
    }
}
