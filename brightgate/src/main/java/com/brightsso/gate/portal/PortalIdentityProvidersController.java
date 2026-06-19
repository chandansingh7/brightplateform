package com.brightsso.gate.portal;

import com.brightsso.identity.domain.IdentityProvider;
import com.brightsso.identity.domain.IdentityProviderType;
import com.brightsso.identity.exception.IdentityException;
import com.brightsso.identity.portal.PortalPermissions;
import com.brightsso.identity.service.CreateIdentityProviderCommand;
import com.brightsso.identity.service.IdentityProviderService;
import com.brightsso.identity.service.UpdateIdentityProviderCommand;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.constraints.NotBlank;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.UUID;

@Controller
@RequestMapping("/portal/identity-providers")
@Validated
public class PortalIdentityProvidersController {

    private final IdentityProviderService identityProviderService;
    private final PortalAuthorization portalAuthorization;
    private final PortalSupport portalSupport;

    public PortalIdentityProvidersController(
            IdentityProviderService identityProviderService,
            PortalAuthorization portalAuthorization,
            PortalSupport portalSupport
    ) {
        this.identityProviderService = identityProviderService;
        this.portalAuthorization = portalAuthorization;
        this.portalSupport = portalSupport;
    }

    @GetMapping
    public String identityProviders(HttpSession session, Model model) {
        UUID tenantId = portalAuthorization.currentTenantId(session);
        portalAuthorization.requirePermission(session, PortalPermissions.IDENTITY_PROVIDERS_READ);
        portalSupport.populateModel(model, session, "identity-providers");
        model.addAttribute("providers", identityProviderService.listByTenant(tenantId));
        return "portal/identity-providers";
    }

    @GetMapping("/new")
    public String newIdentityProviderForm(HttpSession session, Model model) {
        portalAuthorization.requirePermission(session, PortalPermissions.IDENTITY_PROVIDERS_WRITE);
        portalSupport.populateModel(model, session, "identity-providers");
        model.addAttribute("pageTitle", "Add identity provider");
        return "portal/identity-provider-form";
    }

    @PostMapping
    public String createIdentityProvider(
            @RequestParam @NotBlank String name,
            @RequestParam IdentityProviderType providerType,
            @RequestParam @NotBlank String configJson,
            @RequestParam(required = false) Boolean enabled,
            @RequestParam(defaultValue = "0") int displayOrder,
            @RequestParam(required = false) String emailDomains,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {
        portalAuthorization.requirePermission(session, PortalPermissions.IDENTITY_PROVIDERS_WRITE);
        UUID tenantId = portalAuthorization.currentTenantId(session);
        try {
            IdentityProvider provider = identityProviderService.create(new CreateIdentityProviderCommand(
                    tenantId, name, providerType, configJson.trim(), enabled == null || enabled, displayOrder,
                    IdentityProviderService.parseEmailDomains(emailDomains)
            ));
            redirectAttributes.addFlashAttribute("created", true);
            return "redirect:/portal/identity-providers/" + provider.getId();
        } catch (IdentityException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/portal/identity-providers/new";
        }
    }

    @GetMapping("/{id}")
    public String identityProviderDetail(@PathVariable UUID id, HttpSession session, Model model) {
        UUID tenantId = portalAuthorization.currentTenantId(session);
        portalAuthorization.requirePermission(session, PortalPermissions.IDENTITY_PROVIDERS_READ);
        portalSupport.populateModel(model, session, "identity-providers");
        IdentityProvider provider = identityProviderService.getByIdAndTenant(id, tenantId);
        model.addAttribute("provider", provider);
        model.addAttribute("loginPath", PortalSupport.loginPath(provider));
        return "portal/identity-provider-detail";
    }

    @GetMapping("/{id}/edit")
    public String editIdentityProviderForm(@PathVariable UUID id, HttpSession session, Model model) {
        portalAuthorization.requirePermission(session, PortalPermissions.IDENTITY_PROVIDERS_WRITE);
        UUID tenantId = portalAuthorization.currentTenantId(session);
        portalSupport.populateModel(model, session, "identity-providers");
        IdentityProvider provider = identityProviderService.getByIdAndTenant(id, tenantId);
        model.addAttribute("provider", provider);
        model.addAttribute("pageTitle", "Edit identity provider");
        model.addAttribute("emailDomainsText", String.join(", ", provider.getEmailDomains()));
        return "portal/identity-provider-form";
    }

    @PostMapping("/{id}")
    public String updateIdentityProvider(
            @PathVariable UUID id,
            @RequestParam @NotBlank String name,
            @RequestParam @NotBlank String configJson,
            @RequestParam(required = false) Boolean enabled,
            @RequestParam(defaultValue = "0") int displayOrder,
            @RequestParam(required = false) String emailDomains,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {
        portalAuthorization.requirePermission(session, PortalPermissions.IDENTITY_PROVIDERS_WRITE);
        UUID tenantId = portalAuthorization.currentTenantId(session);
        try {
            identityProviderService.update(id, tenantId, new UpdateIdentityProviderCommand(
                    name, configJson.trim(), enabled != null && enabled, displayOrder,
                    IdentityProviderService.parseEmailDomains(emailDomains)
            ));
            redirectAttributes.addFlashAttribute("updated", true);
            return "redirect:/portal/identity-providers/" + id;
        } catch (IdentityException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/portal/identity-providers/" + id + "/edit";
        }
    }
}
