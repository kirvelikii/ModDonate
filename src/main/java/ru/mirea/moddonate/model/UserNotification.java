package ru.mirea.moddonate.model;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name="user_notifications",indexes=@Index(name="idx_notice_recipient_read",columnList="recipient_id,read_at"))
public class UserNotification {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="recipient_id",nullable=false) private AppUser recipient;
    @Column(nullable=false,length=20) private String kind;
    @Column(name="target_id",nullable=false) private Long targetId;
    @Column(nullable=false,length=500) private String text;
    @Column(name="created_at",nullable=false) private LocalDateTime createdAt=LocalDateTime.now();
    @Column(name="read_at") private LocalDateTime readAt;
    protected UserNotification() {}
    public UserNotification(AppUser recipient,String kind,Long targetId,String text){this.recipient=recipient;this.kind=kind;this.targetId=targetId;this.text=text;}
    public Long getId(){return id;}
    public String getKind(){return kind;}
    public Long getTargetId(){return targetId;}
    public String getText(){return text;}
    public LocalDateTime getCreatedAt(){return createdAt;}
    public LocalDateTime getReadAt(){return readAt;}
}
