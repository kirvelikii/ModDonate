package ru.mirea.moddonate.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.mirea.moddonate.model.PaymentRecord;
import ru.mirea.moddonate.model.PaymentStatus;
import java.math.BigDecimal;

public interface PaymentRecordRepository extends JpaRepository<PaymentRecord, Long> {
    @Query("""
            select sum(d.amount) from PaymentRecord p join p.donation d
            where d.modification.id = :modificationId and p.status = :status
            """)
    BigDecimal sumByModificationAndStatus(
            @Param("modificationId") Long modificationId,
            @Param("status") PaymentStatus status);
}
