package br.com.fiap.restaurant.users.dtos.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @NotBlank(message = "Informe a sua senha atual.")
    @Size(max = 72, message = "A senha atual deve ter no maximo 72 caracteres.")
    String senhaAtual,

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @NotBlank(message = "Informe a nova senha.")
    @Size(min = 8, max = 72, message = "A nova senha deve ter de 8 a 72 caracteres.")
    String novaSenha
) {}
