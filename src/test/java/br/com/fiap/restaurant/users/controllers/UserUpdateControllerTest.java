package br.com.fiap.restaurant.users.controllers;

import br.com.fiap.restaurant.security.SecurityConfig;
import br.com.fiap.restaurant.shared.exceptions.ConflictException;
import br.com.fiap.restaurant.shared.exceptions.InvalidInputException;
import br.com.fiap.restaurant.shared.exceptions.ResourceNotFoundException;
import br.com.fiap.restaurant.shared.handlers.GlobalExceptionHandler;
import br.com.fiap.restaurant.users.dtos.request.ChangePasswordRequest;
import br.com.fiap.restaurant.users.dtos.request.UpdateUserRequest;
import br.com.fiap.restaurant.users.dtos.response.UserResponse;
import br.com.fiap.restaurant.users.enums.UserType;
import br.com.fiap.restaurant.users.services.UserAuthenticationService;
import br.com.fiap.restaurant.users.services.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = UserController.class,
        properties = "spring.jackson.deserialization.fail-on-unknown-properties=true"
)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class UserUpdateControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private UserService service;

    @MockitoBean
    private UserAuthenticationService authenticationService;

    private static final String PROFILE_JSON = """
            {
                "name": "Matheus Lima",
                "email": "matheus.lima@example.com",
                "login": "matheus.lima",
                "endereco": "Rua B"
            }
            """;

    private static final String PASSWORD_JSON = """
            {
                "senhaAtual": "senhaAtual123",
                "novaSenha": "novaSenha456"
            }
            """;

    @Test
    @WithMockUser(username = "matheus")
    void updatesProfileWithoutExposingPassword() throws Exception {
        when(service.atualizarPerfil(eq(1L), any(UpdateUserRequest.class), eq("matheus")))
                .thenReturn(new UserResponse(
                        1L, "Matheus Lima", "matheus.lima@example.com", "matheus.lima", "Rua B",
                        UserType.CUSTOMER, LocalDateTime.of(2026, 12, 31, 12, 0)
                ));

        mvc.perform(put("/api/v1/users/1")
                        .contentType(MediaType.APPLICATION_JSON).content(PROFILE_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.login").value("matheus.lima"))
                .andExpect(jsonPath("$.updatedAt").exists())
                .andExpect(jsonPath("$.senha").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        verify(service).atualizarPerfil(
                1L, new UpdateUserRequest("Matheus Lima", "matheus.lima@example.com", "matheus.lima", "Rua B"),
                "matheus"
        );
    }

    @Test
    @WithMockUser(username = "matheus")
    void changesPasswordWithNoResponseBody() throws Exception {
        mvc.perform(patch("/api/v1/users/1/password")
                        .contentType(MediaType.APPLICATION_JSON).content(PASSWORD_JSON))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(service).changePassword(
                1L, new ChangePasswordRequest("senhaAtual123", "novaSenha456"), "matheus"
        );
    }

    @Test
    void rejectsAnonymousProfileUpdate() throws Exception {
        mvc.perform(put("/api/v1/users/1")
                        .contentType(MediaType.APPLICATION_JSON).content(PROFILE_JSON))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        verifyNoInteractions(service);
    }

    @Test
    void rejectsAnonymousPasswordChange() throws Exception {
        mvc.perform(patch("/api/v1/users/1/password")
                        .contentType(MediaType.APPLICATION_JSON).content(PASSWORD_JSON))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        verifyNoInteractions(service);
    }

    @Test
    @WithMockUser(username = "matheus")
    void rejectsPasswordFieldInProfileUpdate() throws Exception {
        String json = PROFILE_JSON.replace(
                "\"endereco\": \"Rua B\"", "\"endereco\": \"Rua B\", \"senha\": \"novaSenha456\""
        );

        mvc.perform(put("/api/v1/users/1")
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        verifyNoInteractions(service);
    }

    @Test
    @WithMockUser(username = "matheus")
    void rejectsProfileFieldInPasswordChange() throws Exception {
        String json = PASSWORD_JSON.replace(
                "\"novaSenha\": \"novaSenha456\"",
                "\"novaSenha\": \"novaSenha456\", \"endereco\": \"Rua C\""
        );

        mvc.perform(patch("/api/v1/users/1/password")
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    @WithMockUser(username = "matheus")
    void rejectsInvalidProfile() throws Exception {
        mvc.perform(put("/api/v1/users/1")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists());

        verifyNoInteractions(service);
    }

    @Test
    @WithMockUser(username = "matheus")
    void rejectsShortNewPassword() throws Exception {
        mvc.perform(patch("/api/v1/users/1/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(PASSWORD_JSON.replace("novaSenha456", "curta")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.novaSenha").exists());

        verifyNoInteractions(service);
    }

    @Test
    @WithMockUser(username = "matheus")
    void returnsConflictOnProfileUpdate() throws Exception {
        when(service.atualizarPerfil(eq(1L), any(UpdateUserRequest.class), eq("matheus")))
                .thenThrow(new ConflictException("E-mail ja cadastrado."));

        mvc.perform(put("/api/v1/users/1")
                        .contentType(MediaType.APPLICATION_JSON).content(PROFILE_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    @WithMockUser(username = "matheus")
    void returnsNotFoundOnProfileUpdate() throws Exception {
        when(service.atualizarPerfil(eq(99L), any(UpdateUserRequest.class), eq("matheus")))
                .thenThrow(new ResourceNotFoundException("Usuario nao encontrado."));

        mvc.perform(put("/api/v1/users/99")
                        .contentType(MediaType.APPLICATION_JSON).content(PROFILE_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @WithMockUser(username = "bruno")
    void forbidsUpdatingAnotherUser() throws Exception {
        when(service.atualizarPerfil(eq(1L), any(UpdateUserRequest.class), eq("bruno")))
                .thenThrow(new AccessDeniedException("Operacao nao permitida."));

        mvc.perform(put("/api/v1/users/1")
                        .contentType(MediaType.APPLICATION_JSON).content(PROFILE_JSON))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @WithMockUser(username = "bruno")
    void forbidsChangingAnotherUsersPassword() throws Exception {
        doThrow(new AccessDeniedException("Operacao nao permitida."))
                .when(service).changePassword(eq(1L), any(ChangePasswordRequest.class), eq("bruno"));

        mvc.perform(patch("/api/v1/users/1/password")
                        .contentType(MediaType.APPLICATION_JSON).content(PASSWORD_JSON))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @WithMockUser(username = "matheus")
    void reportsIncorrectCurrentPasswordAsBadRequest() throws Exception {
        doThrow(new InvalidInputException("A senha atual esta incorreta."))
                .when(service).changePassword(eq(1L), any(ChangePasswordRequest.class), eq("matheus"));

        mvc.perform(patch("/api/v1/users/1/password")
                        .contentType(MediaType.APPLICATION_JSON).content(PASSWORD_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("A senha atual esta incorreta."));
    }

    @Test
    @WithMockUser(username = "matheus")
    void rejectsNonPositiveUserId() throws Exception {
        mvc.perform(put("/api/v1/users/0")
                        .contentType(MediaType.APPLICATION_JSON).content(PROFILE_JSON))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    @WithMockUser(username = "matheus")
    void rejectsFormSubmissionToProfileUpdate() throws Exception {
        mvc.perform(put("/api/v1/users/1")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .content("name=Matheus&email=matheus@example.com&login=matheus&endereco=Rua"))
                .andExpect(status().isUnsupportedMediaType());

        verifyNoInteractions(service);
    }
}