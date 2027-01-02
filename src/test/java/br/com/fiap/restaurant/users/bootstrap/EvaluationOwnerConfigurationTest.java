package br.com.fiap.restaurant.users.bootstrap;

import br.com.fiap.restaurant.users.repository.UserRepository;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

public class EvaluationOwnerConfigurationTest {
    private final ApplicationContextRunner runner = new ApplicationContextRunner()
        .withUserConfiguration(EvaluationOwnerConfiguration.class);

    @Test
    void disablesInitializerByDefault() {
        runner.run(context -> {
            assertThat(context).doesNotHaveBean(
                EvaluationOwnerInitializer.class
            );
            assertThat(context).doesNotHaveBean(EvaluationOwnerProperties.class);
        });
    }

    @Test
    void enablesInitializerOnlyWithEvaluationProfile() {
        UserRepository repository = mock(UserRepository.class);
        runner.withInitializer(context -> context.getEnvironment().setActiveProfiles("evaluation"))
            .withBean(UserRepository.class, () -> repository)
            .withBean(PasswordEncoder.class, () -> mock(PasswordEncoder.class))
            .withBean(Validator.class, () -> mock(Validator.class))
            .run(context -> {
                assertThat(context).hasSingleBean(EvaluationOwnerInitializer.class);
                assertThat(context).hasSingleBean(EvaluationOwnerProperties.class);

                verifyNoInteractions(repository);
            });
    }
}
