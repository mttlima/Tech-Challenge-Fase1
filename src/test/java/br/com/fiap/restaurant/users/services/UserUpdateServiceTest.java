package br.com.fiap.restaurant.users.services;

import br.com.fiap.restaurant.shared.exceptions.ConflictException;
import br.com.fiap.restaurant.shared.exceptions.InvalidInputException;
import br.com.fiap.restaurant.shared.exceptions.ResourceNotFoundException;
import br.com.fiap.restaurant.users.dtos.request.ChangePasswordRequest;
import br.com.fiap.restaurant.users.dtos.request.UpdateUserRequest;
import br.com.fiap.restaurant.users.entities.User;
import br.com.fiap.restaurant.users.enums.UserType;
import br.com.fiap.restaurant.users.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserUpdateServiceTest {

    @Mock
    private UserRepository repository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService service;

    private User user;

    @BeforeEach
    void setUp() {
        user = new User("Matheus", "matheus@example.com", "matheus", "old-hash", "Rua A", UserType.CUSTOMER);
        ReflectionTestUtils.setField(user, "id", 1L);
    }

    @Test
    void updatesOwnProfileAndPreservesPasswordAndType() {
        when(repository.findById(1L)).thenReturn(Optional.of(user));
        when(repository.saveAndFlush(user)).thenReturn(user);

        var response = service.atualizarPerfil(1L, updateRequest(), "matheus");

        assertThat(response.name()).isEqualTo("Matheus Lima");
        assertThat(response.email()).isEqualTo("matheus.lima@example.com");
        assertThat(response.login()).isEqualTo("matheus.lima");
        assertThat(response.endereco()).isEqualTo("Rua B");
        assertThat(user.getPasswordHash()).isEqualTo("old-hash");
        assertThat(user.getUserType()).isEqualTo(UserType.CUSTOMER);
        verify(repository).existsByEmailAndIdNot("matheus.lima@example.com", 1L);
        verify(repository).existsByLoginAndIdNot("matheus.lima", 1L);
        verify(repository).saveAndFlush(user);
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void permitsKeepingCurrentEmailAndLogin() {
        when(repository.findById(1L)).thenReturn(Optional.of(user));
        when(repository.saveAndFlush(user)).thenReturn(user);

        service.atualizarPerfil(
                1L, new UpdateUserRequest("Matheus", "matheus@example.com", "matheus", "Rua A"), "matheus"
        );

        verify(repository).existsByEmailAndIdNot("matheus@example.com", 1L);
        verify(repository).existsByLoginAndIdNot("matheus", 1L);
        verify(repository).saveAndFlush(user);
    }

    @Test
    void rejectsEmailUsedByAnotherUser() {
        when(repository.findById(1L)).thenReturn(Optional.of(user));
        when(repository.existsByEmailAndIdNot("matheus.lima@example.com", 1L)).thenReturn(true);

        assertThatThrownBy(() -> service.atualizarPerfil(1L, updateRequest(), "matheus"))
                .isInstanceOf(ConflictException.class);

        assertThat(user.getEmail()).isEqualTo("matheus@example.com");
        verify(repository, never()).saveAndFlush(any(User.class));
    }

    @Test
    void rejectsLoginUsedByAnotherUser() {
        when(repository.findById(1L)).thenReturn(Optional.of(user));
        when(repository.existsByLoginAndIdNot("matheus.lima", 1L)).thenReturn(true);

        assertThatThrownBy(() -> service.atualizarPerfil(1L, updateRequest(), "matheus"))
                .isInstanceOf(ConflictException.class);

        assertThat(user.getLogin()).isEqualTo("matheus");
        verify(repository, never()).saveAndFlush(any(User.class));
    }

    @Test
    void rejectsChangingAnotherUsersProfile() {
        when(repository.findById(1L)).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> service.atualizarPerfil(1L, updateRequest(), "bruno"))
                .isInstanceOf(AccessDeniedException.class);

        verify(repository, never()).saveAndFlush(any(User.class));
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void reportsMissingUserOnUpdate() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.atualizarPerfil(99L, updateRequest(), "matheus"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void changesOwnPasswordWithoutChangingProfile() {
        when(repository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("senhaAtual123", "old-hash")).thenReturn(true);
        when(passwordEncoder.encode("novaSenha456")).thenReturn("new-hash");

        service.changePassword(1L, passwordRequest(), "matheus");

        assertThat(user.getPasswordHash()).isEqualTo("new-hash");
        assertThat(user.getName()).isEqualTo("Matheus");
        assertThat(user.getEmail()).isEqualTo("matheus@example.com");
        assertThat(user.getLogin()).isEqualTo("matheus");
        assertThat(user.getAddress()).isEqualTo("Rua A");
        assertThat(user.getUserType()).isEqualTo(UserType.CUSTOMER);
        verify(repository).saveAndFlush(user);
    }

    @Test
    void rejectsIncorrectCurrentPassword() {
        when(repository.findById(1L)).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> service.changePassword(1L, passwordRequest(), "matheus"))
                .isInstanceOf(InvalidInputException.class)
                .hasMessage("A senha atual esta incorreta.");

        assertThat(user.getPasswordHash()).isEqualTo("old-hash");
        verify(passwordEncoder, never()).encode(any(String.class));
        verify(repository, never()).saveAndFlush(any(User.class));
    }

    @Test
    void rejectsChangingAnotherUsersPassword() {
        when(repository.findById(1L)).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> service.changePassword(1L, passwordRequest(), "bruno"))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(passwordEncoder);
        verify(repository, never()).saveAndFlush(any(User.class));
    }

    @Test
    void rejectsNewPasswordAboveBcryptByteLimit() {
        when(repository.findById(1L)).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> service.changePassword(
                1L, new ChangePasswordRequest("senhaAtual123", "é".repeat(40)), "matheus"
        )).isInstanceOf(InvalidInputException.class);

        verifyNoInteractions(passwordEncoder);
        verify(repository, never()).saveAndFlush(any(User.class));
    }

    @Test
    void rejectsCurrentPasswordAboveBcryptByteLimit() {
        when(repository.findById(1L)).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> service.changePassword(
                1L, new ChangePasswordRequest("é".repeat(40), "novaSenha456"), "matheus"
        )).isInstanceOf(InvalidInputException.class);

        verifyNoInteractions(passwordEncoder);
        verify(repository, never()).saveAndFlush(any(User.class));
    }

    @Test
    void reportsMissingUserOnPasswordChange() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.changePassword(99L, passwordRequest(), "matheus"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    private static UpdateUserRequest updateRequest() {
        return new UpdateUserRequest(
                " Matheus Lima ", "MATHEUS.LIMA@EXAMPLE.COM", "MATHEUS.LIMA", " Rua B "
        );
    }

    private static ChangePasswordRequest passwordRequest() {
        return new ChangePasswordRequest("senhaAtual123", "novaSenha456");
    }
}


