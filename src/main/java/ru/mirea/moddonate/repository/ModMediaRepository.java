package ru.mirea.moddonate.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import ru.mirea.moddonate.model.ModMedia;
import java.util.List;
import java.util.Optional;

public interface ModMediaRepository extends JpaRepository<ModMedia, Long> {
    List<ModMedia> findByModificationIdOrderByCoverDescIdAsc(Long modificationId);
    Optional<ModMedia> findByShareToken(String shareToken);
    @Query("select distinct f.modification.id from ModMedia f where f.image = true")
    List<Long> findModificationsWithImages();
}
