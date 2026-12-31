package br.com.fiap.restaurant.users.dtos.response;

import br.com.fiap.restaurant.users.enums.UserType;
import java.time.LocalDateTime;

public record UserResponse (
    Long id,
    String name,
    String email,
    String login,
    String endereco,
    UserType tipoUsuario,
    LocalDateTime updatedAt
) {}