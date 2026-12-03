package ru.mirea.moddonate.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.moddonate.model.DevelopmentPost;
import java.util.*;
public interface DevelopmentPostRepository extends JpaRepository<DevelopmentPost,Long> {
    List<DevelopmentPost> findByModificationIdOrderByCreatedAtDescIdDesc(Long modificationId);
}
