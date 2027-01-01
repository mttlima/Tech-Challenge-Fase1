package br.com.fiap.restaurant.users.controllers;

import br.com.fiap.restaurant.users.dtos.request.ChangePasswordRequest;
import br.com.fiap.restaurant.users.dtos.request.CreateUserRequest;
import br.com.fiap.restaurant.users.dtos.request.UpdateUserRequest;
import br.com.fiap.restaurant.users.dtos.response.UserPageResponse;
import br.com.fiap.restaurant.users.dtos.response.UserResponse;
import br.com.fiap.restaurant.users.services.UserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("api/v1/users")
public class UserController {
    
    private final UserService service;

    public UserController(UserService service) {
        this.service = service;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<UserResponse> create(@Valid @RequestBody
        CreateUserRequest request) {
        UserResponse response = service.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(response.id())
            .toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping
    public UserPageResponse search (
        @RequestParam(name = "name", defaultValue = "") @Size(max = 150) String name,
        @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
        @RequestParam(name = "size", defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return service.search(name, page, size);
    }

    @GetMapping("/{id}")
    public UserResponse findByidResponse(@PathVariable("id") @Positive Long id) {
        return service.findById(id);
    }

    @PutMapping(path = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public UserResponse atualizarPerfil(
        @PathVariable("id") @Positive Long id,
        @Valid @RequestBody UpdateUserRequest request,
        Authentication authentication
    ) {
        return service.atualizarPerfil(id, request, authentication.getName());
    }

    @PatchMapping(path = "/{id}/password", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> changePassword(
        @PathVariable("id") @Positive Long id,
        @Valid @RequestBody ChangePasswordRequest request,
        Authentication authentication
    )   {
        service.changePassword(id, request, authentication.getName());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(
        @PathVariable("id") @Positive Long id,
        Authentication authentication
    )   {
            service.excluir(id, authentication.getName());
            return ResponseEntity.noContent().build();
        }
}
