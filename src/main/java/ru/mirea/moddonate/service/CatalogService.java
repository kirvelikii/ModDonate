package ru.mirea.moddonate.service;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.moddonate.repository.ModificationRepository;
import ru.mirea.moddonate.model.Modification;
import java.util.List;
@Service
public class CatalogService {
    private final ModificationRepository repository;
    public CatalogService(ModificationRepository repository) { this.repository = repository; }
    @Transactional(readOnly = true)
    public List<Modification> search(String q, Long gameId) {
        return repository.search(q == null ? "" : q.trim(), gameId == null ? 0L : gameId);
    }
}
