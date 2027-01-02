package br.com.fiap.restaurant.auth.services;

import br.com.fiap.restaurant.users.dtos.request.LoginRequest;
import br.com.fiap.restaurant.users.repository.UserRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AuthServiceTest {

    @Mock DaoAuthenticationProvider provider;
    @InjectMocks private AuthService service;

    @Test
    void validatesNormalizedLogin() {
        when(provider.authenticate(any(Authentication.class))).thenReturn(UsernamePasswordAuthenticationToken.authenticated("matheus", null, List.of()));

        var response = service.login(new LoginRequest(" MATHEUS ", "senha12345"));
        assertThat(response.login()).isEqualTo("matheus");
        assertThat(response.autenticado()).isTrue();

        var captor = ArgumentCaptor.forClass(Authentication.class);
        verify(provider).authenticate(captor.capture());
        assertThat(captor.getValue().getName()).isEqualTo("matheus");
        assertThat(captor.getValue().getCredentials()).isEqualTo("senha12345");
    }

    @Test
    void propagatesInvalidCredentials() {
        when(provider.authenticate(any(Authentication.class)))
            .thenThrow(new BadCredentialsException("Credenciais invalidas"));

        assertThatThrownBy(() -> service.login(new LoginRequest("matheus", "incorreta")))
            .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void rejectsPasswordAboveByteLimit() {
        assertThatThrownBy(() -> service.login(new LoginRequest("matheus", "é".repeat(40))))
            .isInstanceOf(BadCredentialsException.class);
            verifyNoInteractions(provider);
    }

}