package ru.mirea.moddonate.model;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.math.BigDecimal;
@Entity
@Table(name="development_posts",indexes=@Index(columnList="modification_id"))
public class DevelopmentPost {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="modification_id",nullable=false) private Modification modification;
    @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="user_id",nullable=false) private AppUser user;
    @Column(name="created_at",nullable=false) private LocalDateTime createdAt=LocalDateTime.now();
    protected DevelopmentPost() {}
    public DevelopmentPost(Modification modification,AppUser user){this.modification=modification;this.user=user;}
    public Long getId(){return id;} public Modification getModification(){return modification;}
    public AppUser getUser(){return user;} public LocalDateTime getCreatedAt(){return createdAt;}
    @Column(nullable=false,length=150) private String title;
    @Column(nullable=false,length=10000) private String body;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private PostAccess access;
    @Column(name="minimum_amount",nullable=false,precision=12,scale=2) private BigDecimal minimumAmount;
    public String getTitle(){return title;} public String getBody(){return body;}
    public PostAccess getAccess(){return access;} public BigDecimal getMinimumAmount(){return minimumAmount;}
    public void setContent(String title,String body,PostAccess access,BigDecimal minimumAmount){this.title=title;this.body=body;this.access=access;this.minimumAmount=minimumAmount;}

}
