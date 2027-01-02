package br.com.fiap.restaurant.users.bootstrap;

import br.com.fiap.restaurant.users.entities.User;
import br.com.fiap.restaurant.users.enums.UserType;
import br.com.fiap.restaurant.users.repository.UserRepository;
import jakarta.validation.Validator;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

//A transacao e aberta pelo Spring quando ApplicationRunner e executado como bean na inicializacao real. Nos testes unitarios, o repository e um mock.
public class EvaluationOwnerInitializer implements ApplicationRunner {
    private final UserRepository repository;
    private final PasswordEncoder encoder;
    private final Validator validator;
    private final EvaluationOwnerProperties properties;

    public EvaluationOwnerInitializer(
        UserRepository repository,
        PasswordEncoder encoder,
        Validator validator,
        EvaluationOwnerProperties properties
    ) {
        this.repository = repository;
        this.encoder = encoder;
        this.validator = validator;
        this.properties = properties;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        var request = properties.toRequest();
        if(!validator.validate(request).isEmpty()) {
            throw new IllegalStateException("Configuracao do dono de avaliacao invalida.");
        }

        if(request.senha().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("Senha de avaliacao excede 72 bytes UTF-8.");
        }

        String login = request.login().strip().toLowerCase(Locale.ROOT);
        String email = request.email().strip().toLowerCase(Locale.ROOT);
        var existing = repository.findByLogin(login);

        if(existing.isPresent()) {
            User user = existing.get();
            if(user.getUserType() != UserType.RESTAURANT_OWNER
                    || !user.getEmail().equals(email)) {
                        throw new IllegalStateException("Login de avaliacao conflita com outro cadastro.");
                    }
                    return;
        }
        
        if(repository.existsByEmail(email)) {
            throw new IllegalStateException("Email de avaliacao ja utilizado.");
        }

        User owner = new User(
            request.name().strip(), email, login, encoder.encode(request.senha()), request.endereco().strip(), UserType.RESTAURANT_OWNER
        );
        repository.saveAndFlush(owner);
    }
}
