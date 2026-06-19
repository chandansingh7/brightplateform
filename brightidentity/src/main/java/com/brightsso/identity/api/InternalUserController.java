package com.brightsso.identity.api;

import com.brightsso.identity.api.dto.CreateUserRequest;
import com.brightsso.identity.api.dto.UserResponse;
import com.brightsso.identity.service.CreateUserCommand;
import com.brightsso.identity.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/internal/users")
public class InternalUserController {

    private final UserService userService;

    public InternalUserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse createUser(@Valid @RequestBody CreateUserRequest request) {
        var command = new CreateUserCommand(
                request.tenantId(),
                request.email(),
                request.displayName(),
                request.roleIds()
        );
        return UserResponse.from(userService.createUser(command));
    }

    @GetMapping("/{id}")
    public UserResponse getUser(@PathVariable UUID id) {
        return UserResponse.from(userService.getUserById(id));
    }
}
