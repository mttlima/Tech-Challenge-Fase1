package br.com.fiap.restaurant.users.controllers;


import br.com.fiap.restaurant.security.SecurityConfig;
import br.com.fiap.restaurant.shared.handlers.GlobalExceptionHandler;
import br.com.fiap.restaurant.shared.exceptions.ResourceNotFoundException;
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
import br.com.fiap.restaurant.shared.exceptions.ResourceNotFoundException;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.apache.tomcat.util.file.ConfigurationSource.Resource;

@WebMvcTest(UserController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
public class UserDeleteControllerTest {

      @Autowired private MockMvc mvc;
      @MockitoBean private UserService service;
      @MockitoBean private UserAuthenticationService authenticationService;

      @Test
      @WithMockUser(username = "matheus")
      void deletesOwnAccount() throws Exception {
        mvc.perform(delete("/api/v1/users/1"))
            .andExpect(status().isNoContent()).andExpect(content().string(""));

        verify(service).excluir(1L, "matheus");
      }

      @Test
      void rejectsAnonymousCaller() throws Exception {
        mvc.perform(delete("/api/v1/users/1"))
            .andExpect(status().isUnauthorized())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
                        
            verifyNoInteractions(service);
      }

    @Test
    @WithMockUser(username = "bruno")
    void forbidsAnotherAccount() throws Exception {
        doThrow(new AccessDeniedException("Operacao nao permitida."))
            .when(service).excluir(1L, "bruno");
        mvc.perform(delete("/api/v1/users/1"))
            .andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @WithMockUser(username = "matheus")
    void reportsUnknownAccount() throws Exception {
        doThrow(new ResourceNotFoundException("Usuario nao encontrado."))
            .when(service).excluir(99L, "matheus");
        mvc.perform(delete("/api/v1/users/99"))
            .andExpect(status().isNotFound()).andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @WithMockUser(username = "matheus")
    void rejectsInvalidId() throws Exception {
        mvc.perform(delete("/api/v1/users/0")).andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }
    
}
