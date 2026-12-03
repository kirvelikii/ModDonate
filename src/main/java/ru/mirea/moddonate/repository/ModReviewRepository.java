package ru.mirea.moddonate.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.moddonate.model.ModReview;
import java.util.*;
public interface ModReviewRepository extends JpaRepository<ModReview,Long> {
    List<ModReview> findByModificationIdOrderByCreatedAtDescIdDesc(Long modificationId);
    Optional<ModReview> findByModificationIdAndUserId(Long modificationId,Long userId);
}
