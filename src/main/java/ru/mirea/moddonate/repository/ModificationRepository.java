package ru.mirea.moddonate.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.mirea.moddonate.model.Modification;
import java.util.List;
public interface ModificationRepository extends JpaRepository<Modification, Long> {
    List<Modification> findAllByOrderByCreatedAtDesc();
    List<Modification> findByAuthorId(Long authorId);
    List<Modification> findByGameId(Long gameId);
    @Query("""
        select m from Modification m join fetch m.game g join fetch m.author
        where (:gameId = 0 or g.id = :gameId)
        and (:q = '' or locate(lower(:q), lower(m.title)) > 0
              or locate(lower(:q), lower(m.description)) > 0)
        order by m.createdAt desc, m.id desc
        """)
    List<Modification> search(@Param("q") String q, @Param("gameId") Long gameId);
}
