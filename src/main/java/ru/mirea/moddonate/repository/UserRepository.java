package ru.mirea.moddonate.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.moddonate.model.AppUser;

import java.util.Optional;

public interface UserRepository extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByUsername(String username);

    Optional<AppUser> findByEmail(String email);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);
}