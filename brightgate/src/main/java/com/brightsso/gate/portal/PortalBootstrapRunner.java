package com.brightsso.gate.portal;

import com.brightsso.auth.credential.CredentialService;
import com.brightsso.gate.config.GateProperties;
import com.brightsso.identity.DefaultTenant;
import com.brightsso.identity.domain.Role;
import com.brightsso.identity.domain.User;
import com.brightsso.identity.repository.RoleRepository;
import com.brightsso.identity.repository.UserRepository;
import com.brightsso.identity.service.CreateUserCommand;
import com.brightsso.identity.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Component
public class PortalBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(PortalBootstrapRunner.class);

    private final GateProperties gateProperties;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserService userService;
    private final CredentialService credentialService;

    public PortalBootstrapRunner(
            GateProperties gateProperties,
            UserRepository userRepository,
            RoleRepository roleRepository,
            UserService userService,
            CredentialService credentialService
    ) {
        this.gateProperties = gateProperties;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.userService = userService;
        this.credentialService = credentialService;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!gateProperties.isPortalBootstrapConfigured()) {
            log.warn("Portal admin not configured — set BRIGHTPLATEFORM_PORTAL_ADMIN_EMAIL and "
                    + "BRIGHTPLATEFORM_PORTAL_ADMIN_PASSWORD in .env, or run ./script/ensure-portal-admin.sh");
            return;
        }

        String email = UserService.normalizeEmail(gateProperties.getPortalAdminEmail());
        var existingUser = userRepository.findByTenantIdAndEmail(DefaultTenant.ID, email);
        if (existingUser.isPresent()) {
            User user = existingUser.get();
            if (credentialService.syncPasswordIfNeeded(user.getId(), gateProperties.getPortalAdminPassword())) {
                log.info("Synced bootstrap portal admin password for {}", email);
            }
            if (!user.isEmailVerified()) {
                user.markEmailVerified();
                userRepository.save(user);
            }
            return;
        }

        Role adminRole = roleRepository.findByTenantIdAndName(DefaultTenant.ID, "admin")
                .orElseThrow(() -> new IllegalStateException("Portal admin role is missing; run Flyway migrations"));

        User user = userService.createUser(new CreateUserCommand(
                DefaultTenant.ID,
                email,
                "Portal Administrator",
                Set.of(adminRole.getId())
        ));
        credentialService.setPassword(user.getId(), gateProperties.getPortalAdminPassword());
        user.markEmailVerified();
        userRepository.save(user);

        log.info("Created bootstrap portal admin account for {}", email);
    }
}
