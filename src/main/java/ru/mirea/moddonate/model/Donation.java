package ru.mirea.moddonate.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "donations")
public class Donation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "donor_id", nullable = false)
    private AppUser donor;

    @ManyToOne(optional = false)
    @JoinColumn(name = "modification_id", nullable = false)
    private Modification modification;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(length = 500)
    private String message;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Donation() {}

    public Donation(AppUser donor, Modification modification,
                    BigDecimal amount, String message) {
        this.donor = donor;
        this.modification = modification;
        this.amount = amount;
        this.message = message;
    }

    public Long getId() { return id; }
    public AppUser getDonor() { return donor; }
    public Modification getModification() { return modification; }
    public BigDecimal getAmount() { return amount; }
    public String getMessage() { return message; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
