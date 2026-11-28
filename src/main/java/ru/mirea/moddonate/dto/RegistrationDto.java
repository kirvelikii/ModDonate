package ru.mirea.moddonate.dto;

import jakarta.validation.constraints.*;

public class RegistrationDto {

    @NotBlank(message = "Введите логин")
    @Pattern(
            regexp = "[a-zA-Z0-9_]{3,30}",
            message = "Логин: от 3 до 30 латинских букв, цифр или _"
    )
    private String username;

    @NotBlank(message = "Введите электронную почту")
    @Email(message = "Некорректная электронная почта")
    @Size(max = 150)
    private String email;

    @NotBlank(message = "Введите пароль")
    @Size(min = 8, max = 72,
            message = "Пароль должен содержать от 8 до 72 символов")
    private String password;

    @NotBlank
    @Pattern(regexp = "DONOR|AUTHOR",
            message = "Недопустимая роль")
    private String role = "DONOR";

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }
}