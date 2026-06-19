package com.brightsso.identity.api;

import com.brightsso.identity.api.dto.ClientResponse;
import com.brightsso.identity.api.dto.CreateClientRequest;
import com.brightsso.identity.service.ClientApplicationService;
import com.brightsso.identity.service.ClientRegistrationResult;
import com.brightsso.identity.service.RegisterClientCommand;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/internal/clients")
public class InternalClientController {

    private final ClientApplicationService clientApplicationService;

    public InternalClientController(ClientApplicationService clientApplicationService) {
        this.clientApplicationService = clientApplicationService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClientResponse createClient(@Valid @RequestBody CreateClientRequest request) {
        var command = new RegisterClientCommand(
                request.tenantId(),
                request.name(),
                request.confidential(),
                request.redirectUris(),
                request.scopes(),
                request.clientPublicKeyPem()
        );
        ClientRegistrationResult result = clientApplicationService.registerClient(command);
        return ClientResponse.from(result.client(), result.plainTextSecret());
    }

    @GetMapping("/{id}")
    public ClientResponse getClient(@PathVariable UUID id) {
        return ClientResponse.from(clientApplicationService.getById(id));
    }

    @GetMapping
    public List<ClientResponse> listClients(@RequestParam UUID tenantId) {
        return clientApplicationService.listByTenant(tenantId).stream()
                .map(ClientResponse::from)
                .toList();
    }
}
