package ru.mirea.moddonate.service;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.data.domain.Sort;
import ru.mirea.moddonate.model.*;
import ru.mirea.moddonate.repository.*;
import java.math.BigDecimal;
import java.util.List;
@Service
public class AdminService {
    private final UserRepository users;
    private final GameRepository games;
    private final ModificationRepository modifications;
    private final PaymentRecordRepository payments;
    public AdminService(UserRepository users, GameRepository games,
                        ModificationRepository modifications, PaymentRecordRepository payments) {
        this.users = users; this.games = games; this.modifications = modifications; this.payments = payments;
    }
    private void requireAdmin(String username) {
        if (username == null || users.findByUsername(username)
                .filter(u -> u.getRole() == Role.ADMIN).isEmpty()) {
            throw new AccessDeniedException("Недостаточно прав");
        }
    }
    @Transactional(readOnly = true)
    public AdminData load(String username) {
        requireAdmin(username);
        var userList = users.findAll(Sort.by("username"));
        var gameList = games.findAll(Sort.by("name"));
        var modList = modifications.search("", 0L);
        var paymentList = payments.findAllForAdmin();
        BigDecimal total = paymentList.stream()
                .filter(p -> p.getStatus() == PaymentStatus.SIMULATED_SUCCESS)
                .map(p -> p.getDonation().getAmount())
                .reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
        return new AdminData(userList, gameList, modList, paymentList, total);
    }
    @Transactional
    public void addGame(String username, String name) {
        requireAdmin(username);
        String clean = name == null ? "" : name.trim();
        if (clean.isBlank() || clean.length() > 150) {
            throw new IllegalArgumentException("Название должно содержать от 1 до 150 символов");
        }
        if (games.findByName(clean).isPresent()) {
            throw new IllegalArgumentException("Игра уже существует");
        }
        games.saveAndFlush(new Game(clean));
    }
    @Transactional
    public void promote(String username, Long id) {
        requireAdmin(username);
        AppUser user = users.findById(id).orElseThrow(() -> new IllegalArgumentException("Пользователь не найден"));
        if (user.getRole() != Role.DONOR) {
            throw new IllegalArgumentException("Назначить роль автора можно только донатеру");
        }
        user.setRole(Role.AUTHOR);
    }
    public record AdminData(List<AppUser> users, List<Game> games,
                            List<Modification> modifications, List<PaymentRecord> payments,
                            BigDecimal total) {}
}
