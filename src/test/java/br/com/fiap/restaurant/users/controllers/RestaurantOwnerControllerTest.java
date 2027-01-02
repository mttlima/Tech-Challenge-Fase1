package br.com.fiap.restaurant.users.controllers;

import br.com.fiap.restaurant.security.SecurityConfig;
import br.com.fiap.restaurant.shared.handlers.GlobalExceptionHandler;
import br.com.fiap.restaurant.users.dtos.request.CreateUserRequest;
import br.com.fiap.restaurant.users.entities.User;
import br.com.fiap.restaurant.users.repository.UserRepository;
import br.com.fiap.restaurant.users.services.UserAuthenticationService;
import br.com.fiap.restaurant.users.services.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
    controllers = RestaurantOwnerController.class,
    properties = "spring.jackson.deserialization.fail-on-unknown-properties=true"
)
@Import({SecurityConfig.class, GlobalExceptionHandler.class, UserService.class})
public class RestaurantOwnerControllerTest {
    
    @Autowired private MockMvc mvc;
    @Autowired private UserService service;
    @Autowired private PasswordEncoder encoder;
    @MockitoBean private UserRepository repository;
    @MockitoBean private UserAuthenticationService authenticationService;

    private static final String PATH = "/api/v1/users/restaurant-owners";
    private static final String JSON = """
            {"name":"Matheus","email":"matheus@example.com","login":"matheus",
             "senha":"senha12345","endereco":"Rua A"}
            """;

    @Test
    @WithMockUser(username = "owner", roles = "RESTAURANT_OWNER")
    void createsOwnerWithRealServiceAndBcrypt() throws Exception {
        when(repository.saveAndFlush(any(User.class))).thenAnswer(i -> {
            User user = i.getArgument(0);
            ReflectionTestUtils.setField(user, "id", 2L);
            ReflectionTestUtils.setField(user, "updatedAt", LocalDateTime.of(2027, 1, 2, 12, 0));
            return user;
        });
        mvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content(JSON))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/v1/users/2"))
                .andExpect(jsonPath("$.tipoUsuario").value("RESTAURANT_OWNER"))
                .andExpect(jsonPath("$.updatedAt").exists())
                .andExpect(jsonPath("$.senha").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
        var captor = ArgumentCaptor.forClass(User.class);
        verify(repository).saveAndFlush(captor.capture());
        assertThat(encoder.matches("senha12345", captor.getValue().getPasswordHash())).isTrue();
    }

    @Test
    void rejectsAnonymousCaller() throws Exception {
        mvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content(JSON))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        verifyNoInteractions(repository);
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void rejectsCustomer() throws Exception {
        mvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content(JSON))
                .andExpect(status().isForbidden());
        verifyNoInteractions(repository);
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void protectsServiceEvenWithoutHttp() {
        var request = new CreateUserRequest("Matheus", "matheus@example.com",
                "matheus", "senha12345", "Rua A");
        assertThatThrownBy(() -> service.createRestaurantOwner(request))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(repository);
    }

    @Test
    @WithMockUser(roles = "RESTAURANT_OWNER")
    void rejectsMissingFields() throws Exception {
        mvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(repository);
    }

    @Test
    @WithMockUser(roles = "RESTAURANT_OWNER")
    void rejectsClientSelectedType() throws Exception {
        mvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON)
                        .content(JSON.replace("}", ",\"tipoUsuario\":\"CUSTOMER\"}")))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(repository);
    }

    @Test
    @WithMockUser(roles = "RESTAURANT_OWNER")
    void reportsDuplicateEmail() throws Exception {
        when(repository.existsByEmail("matheus@example.com")).thenReturn(true);
        mvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content(JSON))
                .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(roles = "RESTAURANT_OWNER")
    void rejectsFormInput() throws Exception {
        mvc.perform(post(PATH).contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .content("name=Matheus"))
                .andExpect(status().isUnsupportedMediaType());
        verifyNoInteractions(repository);
    }
}

