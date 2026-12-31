package br.com.fiap.restaurant.users.services;

import br.com.fiap.restaurant.users.entities.User;
import br.com.fiap.restaurant.users.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class UserAuthenticationService implements UserDetailsService {
    
    private final UserRepository repository;

    public UserAuthenticationService(UserRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) {
        String login = username.strip().toLowerCase(Locale.ROOT);
        User user = repository.findByLogin(login)
            .orElseThrow(() -> new UsernameNotFoundException("Credenciais inválidas."));

        return org.springframework.security.core.userdetails.User
            .withUsername(user.getLogin())
            .password(user.getPasswordHash())
            .roles(user.getUserType().name())
            .build();
    }
}
