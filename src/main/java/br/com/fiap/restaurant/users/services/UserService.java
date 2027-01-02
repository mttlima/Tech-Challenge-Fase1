package br.com.fiap.restaurant.users.services;

import br.com.fiap.restaurant.shared.exceptions.ConflictException;
import br.com.fiap.restaurant.shared.exceptions.InvalidInputException;
import br.com.fiap.restaurant.shared.exceptions.ResourceNotFoundException;
import br.com.fiap.restaurant.users.dtos.request.ChangePasswordRequest;
import br.com.fiap.restaurant.users.dtos.request.CreateUserRequest;
import br.com.fiap.restaurant.users.dtos.request.UpdateUserRequest;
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
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;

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
        return persistNewUser(request, UserType.CUSTOMER);
    }

    @Transactional
    @PreAuthorize("hasRole('RESTAURANT_OWNER')")
    public UserResponse createRestaurantOwner(CreateUserRequest request) {
        return persistNewUser(request, UserType.RESTAURANT_OWNER);
    }

    @Transactional
    public UserResponse atualizarPerfil(
            Long id,
            UpdateUserRequest request,
            String authenticatedLogin) {
        User user = findUser(id);
        requiredOwner(user, authenticatedLogin);

        String email = normalize(request.email());
        String login = normalize(request.login());

        if (repository.existsByEmailAndIdNot(email, id)) {
            throw new ConflictException("E-mail ja cadastrado.");
        }

        if (repository.existsByLoginAndIdNot(login, id)) {
            throw new ConflictException("Login ja cadastrado.");
        }

        user.atualizarPerfil(
            request.name().strip(),
            email,
            login,
            request.endereco().strip());
        return UserMapper.toResponse(repository.saveAndFlush(user));
    }

    @Transactional
    public void excluir(Long id, String authenticatedLogin) {
        User user = findUser(id);
        requiredOwner(user, authenticatedLogin);
        repository.delete(user);
        repository.flush();
    }

    @Transactional
    public void changePassword(
            Long id,
            ChangePasswordRequest request,
            String authenticatedLogin) {
        User user = findUser(id);
        requiredOwner(user, authenticatedLogin);

        validatePasswordByteLength(request.senhaAtual());
        validatePasswordByteLength(request.novaSenha());

        if(!passwordEncoder.matches(request.senhaAtual(), user.getPasswordHash())) {
            throw new InvalidInputException("A senha atual esta incorreta.");
        }

        user.changePassword(passwordEncoder.encode(request.novaSenha()));
        repository.saveAndFlush(user);
    }



    public UserResponse findById(Long id) {
        return UserMapper.toResponse(findUser(id));
    }

    public UserPageResponse search(String name, int page, int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("name", "id"));
        return UserMapper.toPageResponse(
                repository.findByNameContainingIgnoreCase(name.strip(), pageable));
    }

    private void validatePasswordByteLength(
            String password) {
        if(password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new InvalidInputException("A senha deve ter no maximo 72 bytes em UTF-8.");
        }
    }

    private static String normalize(
            String value) {
        return value.strip().toLowerCase(Locale.ROOT);
    }

    private void requiredOwner(User user, String authenticatedLogin) {
        if(authenticatedLogin == null
                || !user.getLogin().equals(normalize(authenticatedLogin))) {
            throw new AccessDeniedException("Voce so pode alterar seus proprios dados.");
        }
    }

    private User findUser(Long id) {
        return repository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Usuario nao encontrado."));
    }

    private UserResponse persistNewUser(CreateUserRequest request, UserType userType) {
        validatePasswordByteLength(request.senha());
        String email = normalize(request.email());
        String login = normalize(request.login());

        if(repository.existsByEmail(email)) {
            throw new ConflictException("E-mail ja cadastrado.");
        }

        if(repository.existsByLogin(login)) {
            throw new ConflictException("Login ja cadastrado.");
        }

        User user = new User(
            request.name().strip(),
            email,
            login,
            passwordEncoder.encode(request.senha()),
            request.endereco().strip(),
            userType
            );
            return UserMapper.toResponse(repository.saveAndFlush(user));
    }
}
