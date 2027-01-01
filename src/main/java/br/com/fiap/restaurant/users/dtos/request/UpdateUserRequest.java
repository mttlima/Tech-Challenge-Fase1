package br.com.fiap.restaurant.users.dtos.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;


public record UpdateUserRequest(
    @NotBlank(message = "Informe o nome.")
    @Size(max = 150, message = "O nome deve ter no maximo 150 caracteres.")
    String name,

    @NotBlank(message = "Informe o email.")
    @Email(message = "Informe o email valido.")
    @Size(max = 254, message = "O email deve ter no maximo 254 caracteres.")
    String email,

    @NotBlank(message = "Informe o login.")
    @Pattern(
        regexp = "[A-Za-z0-9._-]{3,100}",
        message = "O login deve ter de 3 a 100 letras, numeros, pontos, hifens ou underscores."
    )
    String login,

    @NotBlank(message = "Informe o seu endereco.")
    @Size(max = 500, message = "O endereco deve ter no maximo 500 caracteres.")
    String endereco
) {} 