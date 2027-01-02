package br.com.fiap.restaurant.auth.controllers;

import br.com.fiap.restaurant.auth.services.AuthService;
import br.com.fiap.restaurant.security.SecurityConfig;
import br.com.fiap.restaurant.shared.handlers.GlobalExceptionHandler;
import br.com.fiap.restaurant.users.services.UserAuthenticationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@WebMvcTest(
    controllers = AuthController.class,
    properties = "spring.jackson.deserialization.fail-on-unknown-properties=true"
)
@Import({SecurityConfig.class, GlobalExceptionHandler.class, AuthService.class})
class AuthControllerTest {
    @Autowired private MockMvc mvc;
    @MockitoBean private UserAuthenticationService authenticationService;

    private static final String JSON = """
        {"login":"matheus","senha":"senha12345"}
        """;

    private void existingUser() {
        when(authenticationService.loadUserByUsername("matheus")).thenReturn(
            org.springframework.security.core.userdetails.User.withUsername("matheus")
                .password(new BCryptPasswordEncoder().encode("senha12345"))
                .roles("CUSTOMER").build()
        );
    }

    @Test
    void validatesPublicLoginWithBcrypt() throws Exception {
        existingUser();
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.login").value("matheus"))
            .andExpect(jsonPath("$.autenticado").value(true))
            .andExpect(jsonPath("$.senha").doesNotExist())
            .andExpect(jsonPath("$.passwordHash").doesNotExist())
            .andExpect(jsonPath("$.token").doesNotExist());
    }

    @Test
    void rejectsWrongPassword() throws Exception {
        existingUser();
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(JSON.replace("senha12345", "incorreta")))
            .andExpect(status().isUnauthorized())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.detail").value("Credenciais invalidas."));
    }

    @Test
    void rejectsUnknownLoginWithSameMessage() throws Exception {
        when(authenticationService.loadUserByUsername("matheus")).thenThrow(
            new org.springframework.security.core.userdetails.UsernameNotFoundException("nao existe")
        );
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(JSON))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.detail").value("Credenciais invalidas."));
    }

    @Test
    void rejectsMissingFields() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.login").exists());
        verifyNoInteractions(authenticationService);
    }

    @Test
    void rejectsPrivilegeField() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(JSON.replace("}", ",\"tipoUsuario\":\"RESTAURANT_OWNER\"}")))
            .andExpect(status().isBadRequest());
        verifyNoInteractions(authenticationService);
    }

    @Test
    void rejectsFormInput() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .content("login=matheus&senha=senha12345"))
            .andExpect(status().isUnsupportedMediaType());
        verifyNoInteractions(authenticationService);
    }
}