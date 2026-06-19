package com.brightsso.gate.internal;

import com.brightsso.auth.credential.CredentialService;
import com.brightsso.identity.audit.AuditAction;
import com.brightsso.identity.audit.AuditContext;
import com.brightsso.identity.audit.AuditLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/internal/users")
@Tag(name = "Internal / Ops", description = "Operational APIs — restrict by network policy in production")
@SecurityRequirement(name = "adminApiKey")
public class InternalPasswordController {

    private final CredentialService credentialService;
    private final AuditLogService auditLogService;

    public InternalPasswordController(CredentialService credentialService, AuditLogService auditLogService) {
        this.credentialService = credentialService;
        this.auditLogService = auditLogService;
    }

    @PostMapping("/{id}/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Set user password", description = "Bootstrap or recovery — prefer portal in normal operations.")
    public void setPassword(@PathVariable UUID id, @Valid @RequestBody SetPasswordRequest request) {
        credentialService.setPassword(id, request.password());
        auditLogService.record(
                AuditContext.anonymous(null, null),
                AuditAction.USER_PASSWORD_SET,
                "user",
                id.toString(),
                "Password updated via internal API"
        );
    }

    public record SetPasswordRequest(
            @NotBlank @Size(min = 8, max = 128) String password
    ) {
    }
}
