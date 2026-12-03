package ru.mirea.moddonate.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.moddonate.model.ModComment;
import java.util.*;
public interface ModCommentRepository extends JpaRepository<ModComment,Long> {
    List<ModComment> findByModificationIdOrderByCreatedAtDescIdDesc(Long modificationId);
}
