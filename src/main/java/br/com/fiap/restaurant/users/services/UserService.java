package br.com.fiap.restaurant.users.services;

import br.com.fiap.restaurant.shared.exceptions.ConflictException;
import br.com.fiap.restaurant.shared.exceptions.InvalidInputException;
import br.com.fiap.restaurant.shared.exceptions.ResourceNotFoundException;
import br.com.fiap.restaurant.users.dtos.request.CreateUserRequest;
import br.com.fiap.restaurant.users.dtos.response.UserPageResponse;
import br.com.fiap.restaurant.users.dtos.response.UserResponse;
import br.com.fiap.restaurant.users.entities.User;
import br.com.fiap.restaurant.users.enums.UserType;
import br.com.fiap.restaurant.users.mappers.UserMapper;
import br.com.fiap.restaurant.users.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class UserService {
    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository repository, PasswordEncoder passwordEncoder) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse create(CreateUserRequest request) {
        if(request.senha().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new InvalidInputException("A senha deve ter no maximo 72 bytes em UTF-8.");
        }

        String email = request.email().strip().toLowerCase(Locale.ROOT);
        String login = request.login().strip().toLowerCase(Locale.ROOT);

         if (repository.existsByEmail(email)) {
            throw new ConflictException("E-mail ja cadastrado.");
        }
        if (repository.existsByLogin(login)) {
            throw new ConflictException("Login ja cadastrado.");
        }

        User user = new User(
            request.name().strip(),
            email,
            login,
            passwordEncoder.encode(request.senha()),
            request.endereco().strip(),
            UserType.CUSTOMER
        );

        return UserMapper.toResponse(repository.saveAndFlush(user));

    }

        public UserResponse findById(Long id) {
            User user = repository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado."));
            return UserMapper.toResponse(user);
        }
        
        public UserPageResponse search(String name, int page, int size) {
            PageRequest pageable = PageRequest.of(page, size, Sort.by("name", "id"));
            return UserMapper.toPageResponse(
                repository.findByNameContainingIgnoreCase(name.strip(), pageable)
            );
        }
}
