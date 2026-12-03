package ru.mirea.moddonate.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.moddonate.model.*;
import ru.mirea.moddonate.repository.*;

import java.math.BigDecimal;
import java.util.*;

@Service
public class DashboardService {
    private final UserRepository userRepository;
    private final ModificationRepository modificationRepository;
    private final PaymentRecordRepository paymentRecordRepository;
    private final DonationService donationService;

    public DashboardService(UserRepository userRepository,
                            ModificationRepository modificationRepository,
                            PaymentRecordRepository paymentRecordRepository,
                            DonationService donationService) {
        this.userRepository = userRepository;
        this.modificationRepository = modificationRepository;
        this.paymentRecordRepository = paymentRecordRepository;
        this.donationService = donationService;
    }

    @Transactional(readOnly = true)
    public DashboardData load(String username) {
        AppUser user = userRepository.findByUsername(username)
                .orElseThrow(() -> new AccessDeniedException("Пользователь не найден"));
        boolean author = user.getRole() == Role.AUTHOR || user.getRole() == Role.ADMIN;
        List<PaymentRecord> sent = paymentRecordRepository.findSentByUser(
                user.getId(), PaymentStatus.SIMULATED_SUCCESS);
        List<PaymentRecord> received = author
                ? paymentRecordRepository.findReceivedByUser(user.getId(), PaymentStatus.SIMULATED_SUCCESS)
                : List.of();
        Map<Long, BigDecimal> totals = new HashMap<>();
        for (PaymentRecord payment : received) {
            Donation donation = payment.getDonation();
            totals.merge(donation.getModification().getId(), donation.getAmount(), BigDecimal::add);
        }
        List<ModStats> stats = new ArrayList<>();
        if (author) {
            List<Modification> modifications = new ArrayList<>(
                    modificationRepository.findByAuthorId(user.getId()));
            modifications.sort(Comparator.comparing(Modification::getCreatedAt).reversed());
            for (Modification modification : modifications) {
                BigDecimal total = totals.getOrDefault(modification.getId(), BigDecimal.ZERO.setScale(2));
                stats.add(new ModStats(modification, total,
                        donationService.getProgressPercent(total, modification.getGoalAmount())));
            }
        }
        return new DashboardData(user.getUsername(), author, sent, received, stats,
                total(sent), total(received));
    }

    private BigDecimal total(List<PaymentRecord> payments) {
        return payments.stream().map(p -> p.getDonation().getAmount())
                .reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
    }

    public record DashboardData(String username, boolean author,
                                List<PaymentRecord> sent, List<PaymentRecord> received,
                                List<ModStats> stats, BigDecimal sentTotal,
                                BigDecimal receivedTotal) {}

    public static class ModStats {
        private final Modification modification;
        private final BigDecimal collected;
        private final int progress;

        public ModStats(Modification modification, BigDecimal collected, int progress) {
            this.modification = modification;
            this.collected = collected;
            this.progress = progress;
        }
        public Modification getModification() { return modification; }
        public BigDecimal getCollected() { return collected; }
        public int getProgress() { return progress; }
    }
}
