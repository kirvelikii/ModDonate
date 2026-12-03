package ru.mirea.moddonate.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.moddonate.model.Favorite;
import java.util.*;
public interface FavoriteRepository extends JpaRepository<Favorite,Long> {
    List<Favorite> findByModificationIdOrderByCreatedAtDescIdDesc(Long modificationId);
    Optional<Favorite> findByModificationIdAndUserId(Long modificationId,Long userId);
    List<Favorite> findByUserIdOrderByCreatedAtDescIdDesc(Long userId);
}
