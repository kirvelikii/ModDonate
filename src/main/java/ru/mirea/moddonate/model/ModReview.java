package ru.mirea.moddonate.model;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.math.BigDecimal;
@Entity
@Table(name="mod_reviews",uniqueConstraints=@UniqueConstraint(columnNames={"modification_id","user_id"}),indexes=@Index(columnList="modification_id"))
public class ModReview {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="modification_id",nullable=false) private Modification modification;
    @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="user_id",nullable=false) private AppUser user;
    @Column(name="created_at",nullable=false) private LocalDateTime createdAt=LocalDateTime.now();
    protected ModReview() {}
    public ModReview(Modification modification,AppUser user){this.modification=modification;this.user=user;}
    public Long getId(){return id;} public Modification getModification(){return modification;}
    public AppUser getUser(){return user;} public LocalDateTime getCreatedAt(){return createdAt;}
    @Column(nullable=false) private int rating;
    @Column(nullable=false,length=2000) private String body;
    public int getRating(){return rating;} public String getBody(){return body;}
    public void setContent(int rating,String body){this.rating=rating;this.body=body;}

}
