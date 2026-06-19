package com.brightsso.identity.api;

import com.brightsso.identity.api.dto.CreateUserRequest;
import com.brightsso.identity.domain.Tenant;
import com.brightsso.identity.domain.User;
import com.brightsso.identity.exception.UserNotFoundException;
import com.brightsso.identity.service.CreateUserCommand;
import com.brightsso.identity.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class InternalUserControllerTest {

    @Mock
    private UserService userService;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        InternalUserController controller = new InternalUserController(userService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new IdentityExceptionHandler())
                .build();
        objectMapper = new ObjectMapper();
        objectMapper.findAndRegisterModules();
    }

    @Test
    void createUserReturns201() throws Exception {
        UUID tenantId = UUID.randomUUID();
        Tenant tenant = new Tenant("Default", "default");
        User user = new User(tenant, "user@example.com", "Jane Doe");
        when(userService.createUser(any(CreateUserCommand.class))).thenReturn(user);

        CreateUserRequest request = new CreateUserRequest(
                tenantId,
                "user@example.com",
                "Jane Doe",
                Set.of()
        );

        mockMvc.perform(post("/internal/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("user@example.com"));
    }

    @Test
    void getUserReturnsProfile() throws Exception {
        UUID userId = UUID.randomUUID();
        Tenant tenant = new Tenant("Default", "default");
        User user = new User(tenant, "user@example.com", "Jane Doe");
        when(userService.getUserById(userId)).thenReturn(user);

        mockMvc.perform(get("/internal/users/{id}", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("user@example.com"));
    }

    @Test
    void getUserReturns404WhenMissing() throws Exception {
        UUID userId = UUID.randomUUID();
        when(userService.getUserById(userId)).thenThrow(new UserNotFoundException(userId));

        mockMvc.perform(get("/internal/users/{id}", userId))
                .andExpect(status().isNotFound());
    }
}
