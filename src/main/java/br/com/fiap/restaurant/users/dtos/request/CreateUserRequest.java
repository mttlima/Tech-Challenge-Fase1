package br.com.fiap.restaurant.users.dtos.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateUserRequest (
    @NotBlank(message = "Informe o nome.")
    @Size(max = 150, message = "O nome deve ter no máximo 150 caracteres.")
    String name,

    @NotBlank(message = "Informe o email.")
    @Email(message = "Informe um email válido.")
    @Size(max = 254, message = "O email deve ter no máximo 254 caracteres.")
    String email,

    @NotBlank(message = "Informe o login.")
    @Pattern(
        regexp = "[A-Za-z0-9._-]{3,100}",
        message = "O login deve ter de 3 a 100 letras, numeros, pontos, hifens ou underscores."
    )
    String login,

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @NotBlank(message = "Informe a senha.")
    @Size(min = 8, max = 72, message = "A senha deve ter de 8 a 72 caracteres.")
    String senha,

    @NotBlank(message = "Informe seu endereço.")
    @Size(max = 500, message = "O endereco deve ter no maximo 500 caracteres.")
    String endereco
) {}