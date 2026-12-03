package ru.mirea.moddonate.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import ru.mirea.moddonate.model.*;
import ru.mirea.moddonate.repository.*;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.io.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.*;
import java.security.SecureRandom;
import java.util.*;

@Service
public class MediaService {
    private final ModMediaRepository media;
    private final UserRepository users;
    private final PaymentRecordRepository payments;
    private final EntityManager em;
    private final Path root;
    private final SecureRandom random = new SecureRandom();
    private static final long MB = 1024L * 1024;
    public record FileView(Long id, String name, String versionLabel, String description,
                           long sizeBytes, String accessLabel, boolean allowed) {}
    public record Download(Resource resource, String name, long sizeBytes, boolean image) {}

    public MediaService(ModMediaRepository media, UserRepository users,
                        PaymentRecordRepository payments, EntityManager em,
                        @Value("${moddonate.upload-dir:${user.home}/.moddonate/uploads}") String root) {
        this.media = media; this.users = users; this.payments = payments; this.em = em;
        this.root = Path.of(root).toAbsolutePath().normalize();
    }
    private ResponseStatusException missing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Файл или модификация не найдены");
    }
    private ResponseStatusException denied() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, "Нет доступа к материалу");
    }
    private AppUser user(String username) {
        return username == null ? null : users.findByUsername(username).orElse(null);
    }
    private boolean manages(Modification m, AppUser u) {
        return u != null && (u.getRole() == Role.ADMIN ||
            (u.getRole() == Role.AUTHOR && u.getId().equals(m.getAuthor().getId())));
    }
    private Modification requireManager(Long id, String username, boolean lock) {
        Modification m = lock ? em.find(Modification.class, id, LockModeType.PESSIMISTIC_WRITE)
                              : em.find(Modification.class, id);
        if (m == null) throw missing();
        if (!manages(m, user(username))) throw denied();
        return m;
    }
    private BigDecimal donated(Long id, AppUser u) {
        if (u == null) return BigDecimal.ZERO;
        BigDecimal total = payments.sumByModificationAndDonorAndStatus(id, u.getId(), PaymentStatus.SIMULATED_SUCCESS);
        return total == null ? BigDecimal.ZERO : total;
    }
    private boolean allowed(ModMedia f, AppUser u, BigDecimal total) {
        if (manages(f.getModification(), u)) return true;
        return switch (f.getAccessMode()) {
            case PUBLIC -> true;
            case REGISTERED -> u != null;
            case SUPPORTERS -> u != null && total.signum() > 0;
            case MINIMUM -> u != null && total.compareTo(f.getMinimumAmount()) >= 0;
            case LINK -> false;
        };
    }
    private String label(ModMedia f) {
        return switch (f.getAccessMode()) {
            case PUBLIC -> "Доступно всем";
            case REGISTERED -> "Для зарегистрированных";
            case SUPPORTERS -> "Для поддержавших мод";
            case MINIMUM -> "От " + f.getMinimumAmount().toPlainString() + " ₽";
            case LINK -> "По секретной ссылке";
        };
    }
    @Transactional(readOnly = true)
    public boolean canManage(Long id, String username) {
        Modification m = em.find(Modification.class, id);
        return m != null && manages(m, user(username));
    }
    @Transactional(readOnly = true)
    public List<FileView> files(Long id, String username) {
        AppUser u = user(username); BigDecimal total = donated(id, u);
        return media.findByModificationIdOrderByCoverDescIdAsc(id).stream()
            .filter(f -> !f.isImage() && (f.getAccessMode() != MediaAccess.LINK || manages(f.getModification(), u)))
            .map(f -> new FileView(f.getId(), f.getOriginalName(), f.getVersionLabel(), f.getDescription(),
                f.getSizeBytes(), label(f), allowed(f, u, total))).toList();
    }
    @Transactional(readOnly = true)
    public Set<Long> modificationsWithImages() {
        return new HashSet<>(media.findModificationsWithImages());
    }
    @Transactional(readOnly = true)
    public List<Long> images(Long id) {
        return media.findByModificationIdOrderByCoverDescIdAsc(id).stream().filter(ModMedia::isImage).map(ModMedia::getId).toList();
    }
    @Transactional(readOnly = true)
    public List<ModMedia> management(Long id, String username) {
        requireManager(id, username, false);
        return media.findByModificationIdOrderByCoverDescIdAsc(id);
    }
    private String token() {
        byte[] bytes = new byte[32]; random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
    private BigDecimal minimum(MediaAccess mode, BigDecimal amount) {
        if (mode == null) throw new IllegalArgumentException("Выберите режим доступа");
        if (mode != MediaAccess.MINIMUM) return BigDecimal.ZERO.setScale(2);
        if (amount == null || amount.compareTo(BigDecimal.ONE) < 0 || amount.compareTo(new BigDecimal("9999999999.99")) > 0)
            throw new IllegalArgumentException("Порог должен быть от 1 до 9999999999.99 ₽");
        try { return amount.setScale(2, RoundingMode.UNNECESSARY); }
        catch (ArithmeticException ex) { throw new IllegalArgumentException("Не более двух знаков после запятой"); }
    }
    private String text(String s, int max) {
        s = s == null ? "" : s.trim();
        if (s.length() > max) throw new IllegalArgumentException("Слишком длинное текстовое поле");
        return s;
    }
    private String safeName(String name) {
        if (name == null) throw new IllegalArgumentException("Нет имени файла");
        name = name.replace('\\', '/'); name = name.substring(name.lastIndexOf('/') + 1);
        name = name.replaceAll("[\\p{Cntrl}]", "_").trim();
        if (name.isBlank() || name.length() > 200) throw new IllegalArgumentException("Некорректное имя файла");
        return name;
    }
    private Path path(String key) { return root.resolve(UUID.fromString(key).toString()); }
    private void cleanup(Path p) { try { Files.deleteIfExists(p); } catch (IOException ignored) {} }
    private void sanitizeImage(MultipartFile upload, Path dest) throws IOException {
        try (InputStream input = upload.getInputStream(); ImageInputStream stream = ImageIO.createImageInputStream(input)) {
            if (stream == null) throw new IllegalArgumentException("Некорректное изображение");
            Iterator<ImageReader> readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) throw new IllegalArgumentException("Допустимы PNG и JPEG");
            ImageReader reader = readers.next();
            try {
                String fmt = reader.getFormatName();
                if (!fmt.equalsIgnoreCase("PNG") && !fmt.equalsIgnoreCase("JPEG"))
                    throw new IllegalArgumentException("Допустимы PNG и JPEG");
                reader.setInput(stream, true, true);
                int w = reader.getWidth(0), h = reader.getHeight(0);
                if (w < 1 || h < 1 || w > 4000 || h > 4000 || (long) w * h > 12000000)
                    throw new IllegalArgumentException("Изображение слишком большое (до 4000×4000, 12 Мп)");
                BufferedImage decoded = reader.read(0);
                if (decoded == null || !ImageIO.write(decoded, "png", dest.toFile()))
                    throw new IllegalArgumentException("Не удалось обработать изображение");
                if (Files.size(dest) > 25 * MB) throw new IllegalArgumentException("Изображение после обработки слишком большое");
            } finally { reader.dispose(); }
        }
    }
    @Transactional
    public void upload(Long id, String username, MultipartFile upload, boolean image,
                       String version, String description, MediaAccess mode, BigDecimal amount) {
        Modification m = requireManager(id, username, true);
        if (upload == null || upload.isEmpty() || upload.getSize() > (image ? 5 : 50) * MB)
            throw new IllegalArgumentException(image ? "Изображение до 5 МБ" : "Файл до 50 МБ");
        String name = safeName(upload.getOriginalFilename());
        if (!image && !name.toLowerCase(Locale.ROOT).matches(".*\\.(zip|jar|7z|rar|pak|mcpack|mcaddon|tar|gz)"))
            throw new IllegalArgumentException("Недопустимое расширение файла мода");
        List<ModMedia> existing = media.findByModificationIdOrderByCoverDescIdAsc(id);
        long count = existing.stream().filter(f -> f.isImage() == image).count();
        if (count >= (image ? 10 : 30)) throw new IllegalArgumentException("Достигнут лимит материалов");
        version = text(version, 60); description = text(description, 1000);
        if (image) { mode = MediaAccess.PUBLIC; version = ""; }
        BigDecimal threshold = minimum(mode, amount);
        String key = UUID.randomUUID().toString(); Path dest = path(key);
        try {
            Files.createDirectories(root);
            if (image) sanitizeImage(upload, dest);
            else try (InputStream in = upload.getInputStream()) { Files.copy(in, dest); }
            long size = Files.size(dest);
            if (!image && size > 50 * MB) throw new IllegalArgumentException("Файл слишком большой");
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCompletion(int status) {
                    if (status != STATUS_COMMITTED) cleanup(dest);
                }
            });
            media.saveAndFlush(new ModMedia(m, image, key, name, version, description, size, mode,
                    threshold, mode == MediaAccess.LINK ? token() : null, image && count == 0));
        } catch (IOException ex) { cleanup(dest); throw new IllegalArgumentException("Не удалось сохранить файл или прочитать изображение", ex); }
        catch (RuntimeException ex) { cleanup(dest); throw ex; }
    }
    private ModMedia requireItem(Long modId, Long fileId) {
        ModMedia f = media.findById(fileId).orElseThrow(this::missing);
        if (!f.getModification().getId().equals(modId)) throw missing();
        return f;
    }
    @Transactional
    public void changeAccess(Long id, Long fileId, String username, MediaAccess mode, BigDecimal amount) {
        requireManager(id, username, true); ModMedia f = requireItem(id, fileId);
        if (f.isImage()) throw new IllegalArgumentException("Изображения публичные");
        BigDecimal threshold = minimum(mode, amount);
        String key = mode == MediaAccess.LINK ? (f.getShareToken() == null ? token() : f.getShareToken()) : null;
        f.setAccess(mode, threshold, key);
    }
    @Transactional
    public void rotate(Long id, Long fileId, String username) {
        requireManager(id, username, true); ModMedia f = requireItem(id, fileId);
        if (f.getAccessMode() != MediaAccess.LINK) throw new IllegalArgumentException("Файл не использует секретную ссылку");
        f.setShareToken(token());
    }
    @Transactional
    public void cover(Long id, Long fileId, String username) {
        requireManager(id, username, true); ModMedia f = requireItem(id, fileId);
        if (!f.isImage()) throw new IllegalArgumentException("Выберите изображение");
        for (ModMedia item : media.findByModificationIdOrderByCoverDescIdAsc(id)) if (item.isImage()) item.setCover(item.getId().equals(fileId));
    }
    @Transactional
    public void delete(Long id, Long fileId, String username) {
        requireManager(id, username, true); ModMedia f = requireItem(id, fileId);
        if (f.isCover()) media.findByModificationIdOrderByCoverDescIdAsc(id).stream()
            .filter(x -> x.isImage() && !x.getId().equals(fileId)).findFirst().ifPresent(x -> x.setCover(true));
        Path dest = path(f.getStorageKey()); media.delete(f);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCommit() { cleanup(dest); }
        });
    }
    private Download resource(ModMedia f) {
        Path dest = path(f.getStorageKey());
        if (!Files.isRegularFile(dest) || !Files.isReadable(dest)) throw missing();
        return new Download(new FileSystemResource(dest), f.getOriginalName(), f.getSizeBytes(), f.isImage());
    }
    @Transactional(readOnly = true)
    public Download download(Long fileId, String username) {
        ModMedia f = media.findById(fileId).orElseThrow(this::missing); AppUser u = user(username);
        if (f.getAccessMode() == MediaAccess.LINK && !manages(f.getModification(), u)) throw missing();
        BigDecimal total = (f.getAccessMode() == MediaAccess.MINIMUM || f.getAccessMode() == MediaAccess.SUPPORTERS)
                ? donated(f.getModification().getId(), u) : BigDecimal.ZERO;
        if (!allowed(f, u, total)) throw denied();
        return resource(f);
    }
    @Transactional(readOnly = true)
    public Download shared(String token) {
        if (!token.matches("[A-Za-z0-9_-]{43}")) throw missing();
        ModMedia f = media.findByShareToken(token).orElseThrow(this::missing);
        if (f.isImage() || f.getAccessMode() != MediaAccess.LINK) throw missing();
        return resource(f);
    }
    @Transactional(readOnly = true)
    public Download coverImage(Long id) {
        ModMedia f = media.findByModificationIdOrderByCoverDescIdAsc(id).stream().filter(ModMedia::isImage).findFirst().orElseThrow(this::missing);
        return resource(f);
    }
}
