package ru.mirea.moddonate.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.moddonate.dto.RegistrationDto;
import ru.mirea.moddonate.model.AppUser;
import ru.mirea.moddonate.model.Role;
import ru.mirea.moddonate.repository.UserRepository;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void register(RegistrationDto dto) {

        String email = dto.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (userRepository.existsByUsername(dto.getUsername())) {
            throw new IllegalArgumentException("Логин уже занят");
        }

        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Почта уже используется");
        }

        if (dto.getPassword()
                .getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Пароль слишком длинный");
        }

        Role role = Role.valueOf(dto.getRole());

        if (role == Role.ADMIN) {
            throw new IllegalArgumentException("Недопустимая роль");
        }

        AppUser user = new AppUser();

        user.setUsername(dto.getUsername());
        user.setEmail(email);
        user.setPasswordHash(
                passwordEncoder.encode(dto.getPassword())
        );
        user.setRole(role);

        userRepository.saveAndFlush(user);
    }
}