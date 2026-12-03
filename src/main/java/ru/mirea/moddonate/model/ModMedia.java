package ru.mirea.moddonate.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "mod_media")
public class ModMedia {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    @JoinColumn(name = "modification_id", nullable = false)
    private Modification modification;
    @Column(nullable = false)
    private boolean image;
    @Column(nullable = false)
    private boolean cover;
    @Column(nullable = false, unique = true, length = 36)
    private String storageKey;
    @Column(nullable = false, length = 200)
    private String originalName;
    @Column(nullable = false, length = 60)
    private String versionLabel;
    @Column(nullable = false, length = 1000)
    private String description;
    @Column(nullable = false)
    private long sizeBytes;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MediaAccess accessMode;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal minimumAmount;
    @Column(unique = true, length = 64)
    private String shareToken;
    protected ModMedia() {}
    public ModMedia(Modification modification, boolean image, String storageKey,
                    String originalName, String versionLabel, String description,
                    long sizeBytes, MediaAccess accessMode, BigDecimal minimumAmount,
                    String shareToken, boolean cover) {
        this.modification = modification; this.image = image; this.storageKey = storageKey;
        this.originalName = originalName; this.versionLabel = versionLabel;
        this.description = description; this.sizeBytes = sizeBytes; this.accessMode = accessMode;
        this.minimumAmount = minimumAmount; this.shareToken = shareToken; this.cover = cover;
    }
    public Long getId() { return id; }
    public Modification getModification() { return modification; }
    public boolean isImage() { return image; }
    public boolean isCover() { return cover; }
    public void setCover(boolean cover) { this.cover = cover; }
    public String getStorageKey() { return storageKey; }
    public String getOriginalName() { return originalName; }
    public String getVersionLabel() { return versionLabel; }
    public String getDescription() { return description; }
    public long getSizeBytes() { return sizeBytes; }
    public MediaAccess getAccessMode() { return accessMode; }
    public BigDecimal getMinimumAmount() { return minimumAmount; }
    public String getShareToken() { return shareToken; }
    public void setShareToken(String shareToken) { this.shareToken = shareToken; }
    public void setAccess(MediaAccess mode, BigDecimal minimum, String token) {
        this.accessMode = mode; this.minimumAmount = minimum; this.shareToken = token;
    }
}
