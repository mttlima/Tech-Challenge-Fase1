package br.com.fiap.restaurant.users.bootstrap;

import br.com.fiap.restaurant.users.entities.User;
import br.com.fiap.restaurant.users.enums.UserType;
import br.com.fiap.restaurant.users.repository.UserRepository;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class EvaluationOwnerInitializerTest {
    private static ValidatorFactory factory;
    private UserRepository repository;
    private BCryptPasswordEncoder encoder;

    @BeforeAll static void openValidator() {
        factory = Validation.buildDefaultValidatorFactory();
    }

    @AfterAll static void closeValidator() {
        factory.close();
    }
    
    @BeforeEach void setUp() {
        repository = mock(UserRepository.class);
        encoder = new BCryptPasswordEncoder();
    }

    private EvaluationOwnerInitializer initializer(String senha) {
        var properties = new EvaluationOwnerProperties(
                "Matheus", "MATHEUS@EXAMPLE.COM", "MATHEUS", senha, "Rua A");
        return new EvaluationOwnerInitializer(repository, encoder, factory.getValidator(), properties);
    }

    @Test
    void createsFirstOwnerWithHash() {
        initializer("senha12345").run(null);
        var captor = ArgumentCaptor.forClass(User.class);
        verify(repository).saveAndFlush(captor.capture());
        User owner = captor.getValue();
        assertThat(owner.getLogin()).isEqualTo("matheus");
        assertThat(owner.getUserType()).isEqualTo(UserType.RESTAURANT_OWNER);
        assertThat(encoder.matches("senha12345", owner.getPasswordHash())).isTrue();
    }

    @Test
    void doesNotOverwriteExistingOwnerPassword() {
        User owner = new User("Matheus", "matheus@example.com", "matheus",
                "previous-hash", "Rua A", UserType.RESTAURANT_OWNER);
        when(repository.findByLogin("matheus")).thenReturn(Optional.of(owner));
        initializer("senha12345").run(null);
        verify(repository, never()).saveAndFlush(any(User.class));
        assertThat(owner.getPasswordHash()).isEqualTo("previous-hash");
    }

    @Test
    void refusesPromotingExistingCustomer() {
        User customer = new User("Matheus", "matheus@example.com", "matheus",
                "hash", "Rua A", UserType.CUSTOMER);
        when(repository.findByLogin("matheus")).thenReturn(Optional.of(customer));
        assertThatThrownBy(() -> initializer("senha12345").run(null))
                .isInstanceOf(IllegalStateException.class);
        verify(repository, never()).saveAndFlush(any(User.class));
    }

    @Test
    void refusesDuplicateEmail() {
        when(repository.existsByEmail("matheus@example.com")).thenReturn(true);
        assertThatThrownBy(() -> initializer("senha12345").run(null))
                .isInstanceOf(IllegalStateException.class);
        verify(repository, never()).saveAndFlush(any(User.class));
    }

    @Test
    void rejectsInvalidConfiguration() {
        assertThatThrownBy(() -> initializer("curta").run(null))
                .isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(repository);
    }

    @Test
    void rejectsMultibytePasswordAboveLimit() {
        assertThatThrownBy(() -> initializer("é".repeat(40)).run(null))
                .isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(repository);
    }

    @Test
    void doesNotPrintConfiguredPassword() {
        var properties = new EvaluationOwnerProperties("Matheus", "matheus@example.com",
                "matheus", "senha12345", "Rua A");
        assertThat(properties.toString()).doesNotContain("senha12345");
    }
}