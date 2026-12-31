package br.com.fiap.restaurant.users.services;

import br.com.fiap.restaurant.shared.exceptions.ConflictException;
import br.com.fiap.restaurant.shared.exceptions.InvalidInputException;
import br.com.fiap.restaurant.shared.exceptions.ResourceNotFoundException;
import br.com.fiap.restaurant.users.dtos.request.CreateUserRequest;
import br.com.fiap.restaurant.users.entities.User;
import br.com.fiap.restaurant.users.enums.UserType;
import br.com.fiap.restaurant.users.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class UserServiceTest {
    
    @Mock
    private UserRepository repository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService service;

    @Test
    void createsCustomerWithNormalizedIdentifiersAndEncodedPassword() {
        when(passwordEncoder.encode("senha12345")).thenReturn("encoded-password");
        when(repository.saveAndFlush(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.create(request("senha12345"));

        ArgumentCaptor<User> captured = ArgumentCaptor.forClass(User.class);
        verify(repository).saveAndFlush(captured.capture());
        assertThat(captured.getValue().getPasswordHash()).isEqualTo("encoded-password");
        assertThat(captured.getValue().getUserType()).isEqualTo(UserType.CUSTOMER);
        assertThat(response.email()).isEqualTo("ana@example.com");
        assertThat(response.login()).isEqualTo("ana");
        assertThat(response.name()).isEqualTo("Ana");
        verify(repository).existsByEmail("ana@example.com");
        verify(repository).existsByLogin("ana");
        verify(passwordEncoder).encode("senha12345");
    }

    @Test
    void rejectsDuplicateLoginBeforeSaving() {
        when(repository.existsByLogin("ana")).thenReturn(true);

        assertThatThrownBy(() -> service.create(request("senha12345")))
        .isInstanceOf(ConflictException.class)
        .hasMessage("Login ja cadastrado.");

        verify(repository, never()).saveAndFlush(any(User.class));
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void searchesByNameWithPagination() {
        User user = new User ("Ana", "ana@example.com", "ana", "hash", "Rua A", UserType.CUSTOMER);
        when(repository.findByNameContainingIgnoreCase(eq("ana"), any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of(user), PageRequest.of(0, 20), 1));

        var response = service.search(" ana ", 0, 20);

        assertThat(response.totalDeElementos()).isEqualTo(1);
        assertThat(response.conteudo()).extracting(item -> item.name()).containsExactly("Ana");
        verify(repository).findByNameContainingIgnoreCase(eq("ana"), any(Pageable.class));
    }

    @Test
    void returnsNotFoundForUnknownId() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(99L))
            .isInstanceOf(ResourceNotFoundException.class);
    } 

    
    @Test
    void rejectsDuplicateEmailBeforeSaving() {
        when(repository.existsByEmail("ana@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.create(request("senha12345")))
            .isInstanceOf(ConflictException.class)
            .hasMessage("E-mail ja cadastrado.");

        verify(repository, never()).saveAndFlush(any(User.class));
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void rejectsPasswordsExceedingBcryptByteLimit() {
        assertThatThrownBy(() -> service.create(request("é".repeat(40))))
            .isInstanceOf(InvalidInputException.class);

        verifyNoInteractions(repository, passwordEncoder);
    }

    private static CreateUserRequest request (String password) {
        return new CreateUserRequest(" Ana ", "ANA@EXAMPLE.COM", "ANA", password, " Rua A ");
    }
}
