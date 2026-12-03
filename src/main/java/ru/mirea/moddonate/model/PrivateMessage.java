package ru.mirea.moddonate.model;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name="private_messages", indexes={
    @Index(name="idx_pm_sender_recipient", columnList="sender_id,recipient_id,created_at"),
    @Index(name="idx_pm_recipient_read", columnList="recipient_id,read_at")})
public class PrivateMessage {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional=false, fetch=FetchType.LAZY) @JoinColumn(name="sender_id", nullable=false) private AppUser sender;
    @ManyToOne(optional=false, fetch=FetchType.LAZY) @JoinColumn(name="recipient_id", nullable=false) private AppUser recipient;
    @Column(nullable=false,length=2000) private String body;
    @Column(name="created_at",nullable=false) private LocalDateTime createdAt=LocalDateTime.now();
    @Column(name="read_at") private LocalDateTime readAt;
    protected PrivateMessage() {}
    public PrivateMessage(AppUser sender, AppUser recipient, String body) { this.sender=sender; this.recipient=recipient; this.body=body; }
    public Long getId(){return id;}
    public AppUser getSender(){return sender;}
    public AppUser getRecipient(){return recipient;}
    public String getBody(){return body;}
    public LocalDateTime getCreatedAt(){return createdAt;}
    public LocalDateTime getReadAt(){return readAt;}
}
