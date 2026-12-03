package ru.mirea.moddonate.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.moddonate.dto.ModificationDto;
import ru.mirea.moddonate.model.*;
import ru.mirea.moddonate.repository.*;

import java.util.List;
import java.util.Optional;

@Service
public class ModificationService {

    private final ModificationRepository modificationRepository;
    private final GameRepository gameRepository;
    private final UserRepository userRepository;

    public ModificationService(
            ModificationRepository modificationRepository,
            GameRepository gameRepository,
            UserRepository userRepository) {

        this.modificationRepository = modificationRepository;
        this.gameRepository = gameRepository;
        this.userRepository = userRepository;
    }

    public List<Modification> findAll() {
        return modificationRepository
                .findAllByOrderByCreatedAtDesc();
    }

    public Optional<Modification> findById(Long id) {
        return modificationRepository.findById(id);
    }

    public List<Game> findAllGames() {
        return gameRepository.findAll();
    }

    @Transactional
    public Modification create(
            ModificationDto dto, String username) {

        AppUser author = userRepository
                .findByUsername(username)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Пользователь не найден"));

        if (author.getRole() != Role.AUTHOR
                && author.getRole() != Role.ADMIN) {
            throw new IllegalArgumentException(
                    "Недостаточно прав");
        }

        Game game = gameRepository
                .findById(dto.getGameId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Игра не найдена"));

        Modification modification = new Modification();

        modification.setTitle(dto.getTitle().trim());
        modification.setDescription(dto.getDescription().trim());
        modification.setGame(game);
        modification.setAuthor(author);
        modification.setGoalAmount(dto.getGoalAmount());

        return modificationRepository.save(modification);
    }
}