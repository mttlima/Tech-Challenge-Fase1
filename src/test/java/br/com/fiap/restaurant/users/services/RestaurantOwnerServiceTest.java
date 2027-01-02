package br.com.fiap.restaurant.users.services;

import br.com.fiap.restaurant.shared.exceptions.ConflictException;
import br.com.fiap.restaurant.shared.exceptions.InvalidInputException;
import br.com.fiap.restaurant.users.dtos.request.CreateUserRequest;
import br.com.fiap.restaurant.users.entities.User;
import br.com.fiap.restaurant.users.enums.UserType;
import br.com.fiap.restaurant.users.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RestaurantOwnerServiceTest {
    @Mock private UserRepository repository;
    @Mock private PasswordEncoder encoder;
    @InjectMocks private UserService service;

    @Test
    void createsOwnerWithNormalizedDataAndHash() {
        when(encoder.encode("senha12345")).thenReturn("hash");
        when(repository.saveAndFlush(any(User.class))).thenAnswer(i -> i.getArgument(0));
        var response = service.createRestaurantOwner(request("senha12345"));
        var captor = ArgumentCaptor.forClass(User.class);
        verify(repository).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getPasswordHash()).isEqualTo("hash");
        assertThat(response.tipoUsuario()).isEqualTo(UserType.RESTAURANT_OWNER);
        assertThat(response.email()).isEqualTo("matheus@example.com");
        assertThat(response.login()).isEqualTo("matheus");
    }

    @Test
    void rejectsDuplicateEmail() {
        when(repository.existsByEmail("matheus@example.com")).thenReturn(true);
        assertThatThrownBy(() -> service.createRestaurantOwner(request("senha12345")))
            .isInstanceOf(ConflictException.class);

        verifyNoInteractions(encoder);
        verify(repository, never()).saveAndFlush(any(User.class));
    }

    @Test
    void rejectsPasswordAboveByteLimit() {
        assertThatThrownBy(() -> service.createRestaurantOwner(request("é".repeat(40))))
            .isInstanceOf(InvalidInputException.class);
        
            verifyNoInteractions(repository, encoder);
    }

    private static CreateUserRequest request(String senha) {
    return new CreateUserRequest(" Matheus ", "MATHEUS@EXAMPLE.COM", "MATHEUS", senha, " Rua A ");
    }
}
