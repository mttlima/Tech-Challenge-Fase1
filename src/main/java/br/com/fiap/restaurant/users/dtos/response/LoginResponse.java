package br.com.fiap.restaurant.users.dtos.response;

public record LoginResponse(
    String login, boolean autenticado
) {}
