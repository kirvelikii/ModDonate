package ru.mirea.moddonate.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.moddonate.model.Donation;

public interface DonationRepository extends JpaRepository<Donation, Long> {
}
