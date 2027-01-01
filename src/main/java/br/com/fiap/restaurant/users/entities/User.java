package br.com.fiap.restaurant.users.entities;

import br.com.fiap.restaurant.users.enums.UserType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;


@Entity
@Table(
    name = "users",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_users_email",
            columnNames = "email"
        ),
        @UniqueConstraint(
            name = "uk_users_login",
            columnNames = "login"
        )
    }
)

public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(nullable = false, length = 100)
    private String login;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(nullable = false, length = 500)
    private String address;

    @Enumerated(EnumType.STRING)
    @Column(name = "user_type", nullable = false, length = 30)
    private UserType userType;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected User() {

    }

    public User(
        String name,
            String email,
            String login,
            String passwordHash,
            String address,
            UserType userType
    ) {
        this.name = name;
        this.email = email;
        this.login = login;
        this.passwordHash = passwordHash;
        this.address = address;
        this.userType = userType;
    }

 public void atualizarPerfil(
            String name,
            String email,
            String login,
            String address
    ) {
        this.name = name;
        this.email = email;
        this.login = login;
        this.address = address;
    }

    public void changePassword(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    @PrePersist
    @PreUpdate
    private void updateTimestamp() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getLogin() {
        return login;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getAddress() {
        return address;
    }

    public UserType getUserType() {
        return userType;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}