package br.com.fiap.restaurant.auth.services;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.stereotype.Service;

import br.com.fiap.restaurant.users.dtos.request.LoginRequest;
import br.com.fiap.restaurant.users.dtos.response.LoginResponse;

@Service
public class AuthService {
    private final DaoAuthenticationProvider authenticationProvider;

    public AuthService(DaoAuthenticationProvider authenticationProvider) {
        this.authenticationProvider = authenticationProvider;
    }
    
    public LoginResponse login(LoginRequest request) {
        if(request.senha().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BadCredentialsException("Credenciais invalidas.");
        }

        String login = request.login().strip().toLowerCase(Locale.ROOT);
        var authentication = authenticationProvider.authenticate(
            UsernamePasswordAuthenticationToken.unauthenticated(login, request.senha())
        );
        return new LoginResponse(authentication.getName(), true);
    }
}
