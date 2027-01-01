package br.com.fiap.restaurant.users.controllers;

import br.com.fiap.restaurant.security.SecurityConfig;
import br.com.fiap.restaurant.shared.exceptions.ConflictException;
import br.com.fiap.restaurant.shared.exceptions.ResourceNotFoundException;
import br.com.fiap.restaurant.shared.handlers.GlobalExceptionHandler;
import br.com.fiap.restaurant.users.dtos.request.CreateUserRequest;
import br.com.fiap.restaurant.users.dtos.response.UserPageResponse;
import br.com.fiap.restaurant.users.dtos.response.UserResponse;
import br.com.fiap.restaurant.users.enums.UserType;
import br.com.fiap.restaurant.users.services.UserAuthenticationService;
import br.com.fiap.restaurant.users.services.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
    controllers = UserController.class,
    properties = "spring.jackson.deserialization.fail-on-unknown-properties=true"
)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class UserControllerTest {
    
    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private UserService service;

    @MockitoBean
    private UserAuthenticationService authenticationService;

    private static final String VALID_JSON = """
        {
            "name": "Matheus",
            "email": "matheus@example.com",
            "login": "matheus",
            "senha": "senha12345",
            "endereco": "Rua A"
        }
        """;

    @Test
    void createsUserWithoutAuthenticationAndWithoutExposingPassword() throws Exception {
        when(service.create(any(CreateUserRequest.class))).thenReturn(response());

        mvc.perform(post("/api/v1/users").contentType(MediaType.APPLICATION_JSON).content(VALID_JSON))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/v1/users/1")))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.tipoUsuario").value("CUSTOMER"))
                .andExpect(jsonPath("$.endereco").value("Rua A"))
                .andExpect(jsonPath("$.updatedAt").exists())
                .andExpect(jsonPath("$.senha").doesNotExist())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void rejectsInvalidInputAsProblemDetail() throws Exception {
        mvc.perform(post("/api/v1/users").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.senha").exists());

        verifyNoInteractions(service);
    }

    @Test
    void rejectsClientSelectedUserType() throws Exception {
        String json = VALID_JSON.replace("\"endereco\": \"Rua A\"", "\"endereco\": \"Rua A\", \"tipoUsuario\": \"RESTAURANT_OWNER\"");

        mvc.perform(post("/api/v1/users").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        verifyNoInteractions(service);
    }

    @Test
    void returnsConflictForDuplicateUser() throws Exception {
        when(service.create(any(CreateUserRequest.class))).thenThrow(new ConflictException("E-mail ja cadastrado."));

        mvc.perform(post("/api/v1/users").contentType(MediaType.APPLICATION_JSON).content(VALID_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void handlesConcurrentDuplicateWithoutExposingDatabaseDetails() throws Exception {
        when(service.create(any(CreateUserRequest.class)))
                .thenThrow(new DataIntegrityViolationException("internal SQL details"));

        mvc.perform(post("/api/v1/users").contentType(MediaType.APPLICATION_JSON).content(VALID_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Os dados entram em conflito com um registro existente."));
    }

    @Test
    void rejectsAnonymousSearchAsProblemDetail() throws Exception {
        mvc.perform(get("/api/v1/users").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401));

        verifyNoInteractions(service);
    }

    @Test
    void authenticatesHttpBasicWithPersistedCredentials() throws Exception {
        when(authenticationService.loadUserByUsername("matheus")).thenReturn(
                org.springframework.security.core.userdetails.User.withUsername("matheus")
                        .password(new BCryptPasswordEncoder().encode("senha12345"))
                        .roles("CUSTOMER")
                        .build()
        );
        when(service.search("", 0, 20))
                .thenReturn(new UserPageResponse(List.of(response()), 0, 20, 1, 1));

        mvc.perform(get("/api/v1/users").with(httpBasic("matheus", "senha12345")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conteudo[0].login").value("matheus"));
    }

    @Test
    void rejectsIncorrectHttpBasicPassword() throws Exception {
        when(authenticationService.loadUserByUsername("matheus")).thenReturn(
                org.springframework.security.core.userdetails.User.withUsername("matheus")
                        .password(new BCryptPasswordEncoder().encode("senha12345"))
                        .roles("CUSTOMER")
                        .build()
        );

        mvc.perform(get("/api/v1/users").with(httpBasic("matheus", "incorrect-password")))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401));

        verifyNoInteractions(service);
    }

    @Test
    @WithMockUser(username = "matheus", roles = "CUSTOMER")
    void searchesUsersForAuthenticatedCaller() throws Exception {
        when(service.search("matheus", 0, 20))
                .thenReturn(new UserPageResponse(List.of(response()), 0, 20, 1, 1));

        mvc.perform(get("/api/v1/users").param("name", "matheus"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conteudo[0].name").value("Matheus"))
                .andExpect(jsonPath("$.totalDeElementos").value(1))
                .andExpect(jsonPath("$.totalDePaginas").value(1))
                .andExpect(jsonPath("$.conteudo[0].passwordHash").doesNotExist());
    }

    @Test
    @WithMockUser(username = "matheus", roles = "CUSTOMER")
    void rejectsInvalidPagination() throws Exception {
        mvc.perform(get("/api/v1/users").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        verifyNoInteractions(service);
    }

    @Test
    @WithMockUser(username = "matheus", roles = "CUSTOMER")
    void returnsNotFoundForUnknownUser() throws Exception {
        when(service.findById(99L)).thenThrow(new ResourceNotFoundException("Usuario nao encontrado."));

        mvc.perform(get("/api/v1/users/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    private static UserResponse response() {
        return new UserResponse(
                1L, "Matheus", "matheus@example.com", "matheus", "Rua A", UserType.CUSTOMER,
                LocalDateTime.of(2026, 12, 31, 12, 0)
        );
    }
}