package ru.mirea.moddonate.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.mirea.moddonate.model.PaymentRecord;
import ru.mirea.moddonate.model.PaymentStatus;
import java.math.BigDecimal;
import java.util.List;

public interface PaymentRecordRepository extends JpaRepository<PaymentRecord, Long> {
    @Query("""
            select sum(d.amount) from PaymentRecord p join p.donation d
            where d.modification.id = :modificationId and p.status = :status
            """)
    BigDecimal sumByModificationAndStatus(
            @Param("modificationId") Long modificationId,
            @Param("status") PaymentStatus status);
    @Query("""
            select p from PaymentRecord p
            join fetch p.donation d
            join fetch d.modification m
            join fetch m.author
            join fetch d.donor
            where d.donor.id = :userId and p.status = :status
            order by p.createdAt desc, p.id desc
            """)
    List<PaymentRecord> findSentByUser(
            @Param("userId") Long userId,
            @Param("status") PaymentStatus status);

    @Query("""
            select p from PaymentRecord p
            join fetch p.donation d
            join fetch d.modification m
            join fetch m.author
            join fetch d.donor
            where m.author.id = :userId and p.status = :status
            order by p.createdAt desc, p.id desc
            """)
    List<PaymentRecord> findReceivedByUser(
            @Param("userId") Long userId,
            @Param("status") PaymentStatus status);
    @Query("""
            select p from PaymentRecord p join fetch p.donation d
            join fetch d.modification m join fetch m.author join fetch d.donor
            order by p.createdAt desc, p.id desc
            """)
    List<PaymentRecord> findAllForAdmin();
    @Query("""
            select sum(d.amount) from PaymentRecord p join p.donation d
            where d.modification.id = :modificationId and d.donor.id = :donorId
            and p.status = :status
            """)
    BigDecimal sumByModificationAndDonorAndStatus(
            @Param("modificationId") Long modificationId,
            @Param("donorId") Long donorId,
            @Param("status") PaymentStatus status);
}
