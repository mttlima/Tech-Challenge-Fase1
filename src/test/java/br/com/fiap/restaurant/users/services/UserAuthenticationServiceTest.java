package br.com.fiap.restaurant.users.services;

import br.com.fiap.restaurant.users.entities.User;
import br.com.fiap.restaurant.users.enums.UserType;
import br.com.fiap.restaurant.users.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class UserAuthenticationServiceTest {
    
    @Mock
    private UserRepository repository;

    @InjectMocks
    private UserAuthenticationService service;

    @Test
    void loadsPersistedCredentialsByNormalizedLogin() {
        User user = new User("Matheus", "matheus@example.com", "matheus", "encoded-password", "Rua A", UserType.CUSTOMER);
        when(repository.findByLogin("matheus")).thenReturn(Optional.of(user));

        var details = service.loadUserByUsername(" MATHEUS ");

        assertThat(details.getUsername()).isEqualTo("matheus");
        assertThat(details.getPassword()).isEqualTo("encoded-password");
        assertThat(details.getAuthorities()).extracting(authority -> authority.getAuthority())
            .containsExactly("ROLE_CUSTOMER");
    }

    @Test
    void rejectsUnknownLogin() {
        when(repository.findByLogin("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.loadUserByUsername("missing"))
            .isInstanceOf(UsernameNotFoundException.class);
    }
}
