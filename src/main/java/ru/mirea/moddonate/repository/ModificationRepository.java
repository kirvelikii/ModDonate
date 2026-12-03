package ru.mirea.moddonate.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.moddonate.model.Modification;

import java.util.List;

public interface ModificationRepository
        extends JpaRepository<Modification, Long> {

    List<Modification> findAllByOrderByCreatedAtDesc();

    List<Modification> findByAuthorId(Long authorId);

    List<Modification> findByGameId(Long gameId);
}