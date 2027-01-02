package br.com.fiap.restaurant.users.bootstrap;

import org.springframework.boot.context.properties.ConfigurationProperties;

import br.com.fiap.restaurant.users.dtos.request.CreateUserRequest;

@ConfigurationProperties(prefix = "app.evaluation-owner")
public record EvaluationOwnerProperties(
    String name, String email, String login, String senha, String endereco
) {
    public CreateUserRequest toRequest() {
        return new CreateUserRequest(name, email, login, senha, endereco);
    }

    @Override
    public String toString() {
        return "EvaluationOwnerProperties[credenciais omitidas]";
    }
}
