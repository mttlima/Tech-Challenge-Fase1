package br.com.fiap.restaurant.users.services;

import br.com.fiap.restaurant.shared.exceptions.ResourceNotFoundException;
import br.com.fiap.restaurant.users.entities.User;
import br.com.fiap.restaurant.users.enums.UserType;
import br.com.fiap.restaurant.users.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class UserDeleteServiceTest {
    
    @Mock
    private UserRepository repository;

    @Mock
    private PasswordEncoder encoder;

    @InjectMocks
    private UserService service;

    @Test
    void deletesOwnAccountAndFlushes() {
        User user = new User("Matheus", "matheus@example.com", "matheus", "hash", "Rua A", UserType.CUSTOMER);
        when(repository.findById(1L)).thenReturn(Optional.of(user));
        service.excluir(1L, "matheus");
        var order = inOrder(repository);
        order.verify(repository).findById(1L);
        order.verify(repository).delete(user);
        order.verify(repository).flush();
        verifyNoInteractions(encoder);
    }

    @Test
    void reportsUnknownAccount() {
        when(repository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.excluir(99L, "matheus"))
            .isInstanceOf(ResourceNotFoundException.class);
        verify(repository, never()).delete(any(User.class));
    }

    @Test
    void forbidsDeletingAnotherAccount() {
        User user = new User("Matheus", "matheus@example.com", "matheus", "hash", "Rua A", UserType.CUSTOMER);
        when(repository.findById(1L)).thenReturn(Optional.of(user));
        assertThatThrownBy(() -> service.excluir(1L, "bruno"))
                .isInstanceOf(AccessDeniedException.class);
        verify(repository, never()).delete(any(User.class));
        verify(repository, never()).flush();
    }
}
