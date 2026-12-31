package br.com.fiap.restaurant.users.mappers;


import br.com.fiap.restaurant.users.dtos.response.UserPageResponse;
import br.com.fiap.restaurant.users.dtos.response.UserResponse;
import br.com.fiap.restaurant.users.entities.User;
import org.springframework.data.domain.Page;


public final class UserMapper{

    private UserMapper() {}
    
    public static UserResponse toResponse(User user) {
        return new UserResponse(
            user.getId(),
            user.getName(),
            user.getEmail(),
            user.getLogin(),
            user.getAddress(),
            user.getUserType(),
            user.getUpdatedAt()
        );
    }

    public static UserPageResponse toPageResponse(Page<User> users) {
        return new UserPageResponse(
           users.map(UserMapper::toResponse).getContent(),
            users.getNumber(),
            users.getSize(),
            users.getTotalElements(),
            users.getTotalPages()
        );
    }
}
