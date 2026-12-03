package ru.mirea.moddonate.model;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.math.BigDecimal;
@Entity
@Table(name="mod_comments",indexes=@Index(columnList="modification_id"))
public class ModComment {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="modification_id",nullable=false) private Modification modification;
    @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="user_id",nullable=false) private AppUser user;
    @Column(name="created_at",nullable=false) private LocalDateTime createdAt=LocalDateTime.now();
    protected ModComment() {}
    public ModComment(Modification modification,AppUser user){this.modification=modification;this.user=user;}
    public Long getId(){return id;} public Modification getModification(){return modification;}
    public AppUser getUser(){return user;} public LocalDateTime getCreatedAt(){return createdAt;}
    @Column(nullable=false,length=2000) private String body;
    public String getBody(){return body;} public void setBody(String body){this.body=body;}

}
