package ru.mirea.moddonate.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.moddonate.dto.DonationDto;
import ru.mirea.moddonate.model.*;
import ru.mirea.moddonate.repository.*;
import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class DonationService {
    private final DonationRepository donationRepository;
    private final PaymentRecordRepository paymentRecordRepository;
    private final ModificationRepository modificationRepository;
    private final UserRepository userRepository;
    private final UserNotificationRepository notifications;

    public DonationService(DonationRepository donationRepository,
                           PaymentRecordRepository paymentRecordRepository,
                           ModificationRepository modificationRepository,
                           UserRepository userRepository, UserNotificationRepository notifications) {
        this.donationRepository = donationRepository;
        this.paymentRecordRepository = paymentRecordRepository;
        this.modificationRepository = modificationRepository;
        this.userRepository = userRepository;
        this.notifications = notifications;
    }

    @Transactional
    public void donate(Long modificationId, String username, DonationDto dto) {
        AppUser donor = userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("Пользователь не найден"));
        Modification modification = modificationRepository.findById(modificationId)
                .orElseThrow(() -> new IllegalArgumentException("Модификация не найдена"));

        if (donor.getId().equals(modification.getAuthor().getId())) {
            throw new IllegalArgumentException("Нельзя поддерживать собственную модификацию");
        }

        BigDecimal amount = dto.getAmount();
        if (amount == null || amount.compareTo(BigDecimal.ONE) < 0
                || amount.compareTo(new BigDecimal("9999999999.99")) > 0) {
            throw new IllegalArgumentException("Некорректная сумма пожертвования");
        }
        try {
            amount = amount.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("Допустимо не более двух знаков после запятой");
        }

        String message = dto.getMessage() == null ? "" : dto.getMessage().trim();
        if (message.length() > 500) {
            throw new IllegalArgumentException("Комментарий слишком длинный");
        }

        Donation donation = donationRepository.save(
                new Donation(donor, modification, amount, message));
        paymentRecordRepository.save(
                new PaymentRecord(donation, PaymentStatus.SIMULATED_SUCCESS));
        notifications.save(new UserNotification(modification.getAuthor(), "DONATION", modification.getId(),
                donor.getUsername() + " поддержал модификацию «" + modification.getTitle() + "» на " + amount.toPlainString() + " ₽ (демо)"));
    }

    @Transactional(readOnly = true)
    public BigDecimal getCollectedAmount(Long modificationId) {
        BigDecimal total = paymentRecordRepository.sumByModificationAndStatus(
                modificationId, PaymentStatus.SIMULATED_SUCCESS);
        return total == null ? BigDecimal.ZERO.setScale(2) : total;
    }

    public int getProgressPercent(BigDecimal total, BigDecimal goal) {
        if (goal == null || goal.signum() <= 0) return 0;
        return total.multiply(BigDecimal.valueOf(100))
                .divide(goal, 0, RoundingMode.DOWN)
                .min(BigDecimal.valueOf(100)).intValueExact();
    }
}
