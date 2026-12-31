package br.com.fiap.restaurant.users.dtos.response;

import java.util.List;

public record UserPageResponse (
    List<UserResponse> conteudo,
    int page,
    int size,
    long totalDeElementos,
    int totalDePaginas
) {}
