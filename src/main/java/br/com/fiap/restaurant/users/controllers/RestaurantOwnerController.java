package br.com.fiap.restaurant.users.controllers;

import br.com.fiap.restaurant.users.dtos.request.CreateUserRequest;
import br.com.fiap.restaurant.users.dtos.response.UserResponse;
import br.com.fiap.restaurant.users.repository.UserRepository;
import br.com.fiap.restaurant.users.services.UserService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/users/restaurant-owners")
public class RestaurantOwnerController {
    
    private final UserService service;

    public RestaurantOwnerController(UserService service) {
        this.service = service;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<UserResponse> create(@Valid @RequestBody CreateUserRequest request) {
        UserResponse response = service.createRestaurantOwner(request);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
            .path("/api/v1/users/{id}").buildAndExpand(response.id()).toUri();
        
        return ResponseEntity.created(location).body(response);
    }
 }
