package br.com.fiap.restaurant.users.bootstrap;

import br.com.fiap.restaurant.users.repository.UserRepository;
import jakarta.validation.Validator;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration(proxyBeanMethods = false)
@Profile("evaluation")
@EnableConfigurationProperties(EvaluationOwnerProperties.class)
public class EvaluationOwnerConfiguration {
    
    @Bean
    public EvaluationOwnerInitializer evaluationOwnerInitializer(
        UserRepository repository, PasswordEncoder encoder,
        Validator validator, EvaluationOwnerProperties properties
    ) {
        return new EvaluationOwnerInitializer(repository, encoder, validator, properties);
    }
}
