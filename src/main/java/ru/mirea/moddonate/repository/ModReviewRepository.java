package ru.mirea.moddonate.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.mirea.moddonate.model.ModReview;
import java.util.*;
public interface ModReviewRepository extends JpaRepository<ModReview,Long> {
    List<ModReview> findByModificationIdOrderByCreatedAtDescIdDesc(Long modificationId);
    Optional<ModReview> findByModificationIdAndUserId(Long modificationId,Long userId);

    @Query("""
            select r.modification.id, avg(r.rating), count(r)
            from ModReview r
            where r.modification.id in :ids
            group by r.modification.id
            """)
    List<Object[]> summarizeByModificationIds(@Param("ids") Collection<Long> ids);
}
