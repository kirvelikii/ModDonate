package ru.mirea.moddonate.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.moddonate.model.Game;

import java.util.Optional;

public interface GameRepository extends JpaRepository<Game, Long> {

    Optional<Game> findByName(String name);
}