package ru.mirea.moddonate.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.moddonate.dto.ModificationDto;
import ru.mirea.moddonate.model.*;
import ru.mirea.moddonate.repository.*;
import java.util.NoSuchElementException;

@Service
public class ModificationEditService {
    private final ModificationRepository modificationRepository;
    private final GameRepository gameRepository;
    private final UserRepository userRepository;

    public ModificationEditService(ModificationRepository modificationRepository,
                                   GameRepository gameRepository,
                                   UserRepository userRepository) {
        this.modificationRepository = modificationRepository;
        this.gameRepository = gameRepository;
        this.userRepository = userRepository;
    }

    private Modification requireOwned(Long id, String username) {
        AppUser user = userRepository.findByUsername(username)
                .orElseThrow(() -> new AccessDeniedException("Пользователь не найден"));
        if (user.getRole() != Role.AUTHOR && user.getRole() != Role.ADMIN) {
            throw new AccessDeniedException("Недостаточно прав");
        }
        Modification modification = modificationRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Модификация не найдена"));
        if (user.getRole() != Role.ADMIN && !modification.getAuthor().getId().equals(user.getId())) {
            throw new AccessDeniedException("Нельзя редактировать чужую модификацию");
        }
        return modification;
    }

    @Transactional(readOnly = true)
    public ModificationDto loadForm(Long id, String username) {
        Modification modification = requireOwned(id, username);
        ModificationDto dto = new ModificationDto();
        dto.setTitle(modification.getTitle());
        dto.setDescription(modification.getDescription());
        dto.setGameId(modification.getGame().getId());
        dto.setGoalAmount(modification.getGoalAmount());
        return dto;
    }

    @Transactional
    public void update(Long id, String username, ModificationDto dto) {
        Modification modification = requireOwned(id, username);
        Game game = gameRepository.findById(dto.getGameId())
                .orElseThrow(() -> new IllegalArgumentException("Игра не найдена"));
        modification.setTitle(dto.getTitle().trim());
        modification.setDescription(dto.getDescription().trim());
        modification.setGame(game);
        modification.setGoalAmount(dto.getGoalAmount());
        // JPA сохраняет изменения управляемой сущности при завершении транзакции.
    }
}
