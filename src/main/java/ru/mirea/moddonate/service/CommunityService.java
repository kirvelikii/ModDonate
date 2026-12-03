package ru.mirea.moddonate.service;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import ru.mirea.moddonate.model.*;
import ru.mirea.moddonate.repository.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class CommunityService {
    private final UserRepository users;
    private final ModificationRepository mods;
    private final PaymentRecordRepository payments;
    private final FavoriteRepository favorites;
    private final DevelopmentPostRepository posts;
    private final ModCommentRepository comments;
    private final ModReviewRepository reviews;
    private final UserNotificationRepository notices;
    public CommunityService(UserRepository users,ModificationRepository mods,PaymentRecordRepository payments,FavoriteRepository favorites,DevelopmentPostRepository posts,ModCommentRepository comments,ModReviewRepository reviews,UserNotificationRepository notices){
        this.users=users;this.mods=mods;this.payments=payments;this.favorites=favorites;this.posts=posts;this.comments=comments;this.reviews=reviews;this.notices=notices;
    }
    public record PostRow(Long id,String title,String body,String accessLabel,boolean allowed,boolean canDelete,LocalDateTime createdAt){}
    public record FeedbackRow(Long id,Long userId,String username,String body,int rating,boolean canDelete,LocalDateTime createdAt){}
    public record FavoriteRow(Long id,String title,String game,String author){}
    public record RatingSummary(double average, long count){}

    @Transactional(readOnly = true)
    public Map<Long, RatingSummary> catalogRatings(List<Long> ids) {
        Map<Long, RatingSummary> result = new HashMap<>();
        if (ids.isEmpty()) return result;
        for (Long id : ids) result.put(id, new RatingSummary(0, 0));
        for (Object[] row : reviews.summarizeByModificationIds(ids)) {
            result.put((Long) row[0], new RatingSummary(
                    ((Number) row[1]).doubleValue(), ((Number) row[2]).longValue()));
        }
        return result;
    }
    public record Page(Long id,String title,boolean loggedIn,boolean manage,boolean favorite,boolean canReview,List<PostRow> posts,List<FeedbackRow> comments,List<FeedbackRow> reviews,double average,int reviewCount,int myRating,String myReview){}
    private Modification modification(Long id){return mods.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));}
    private AppUser viewer(String username){return username==null?null:users.findByUsername(username).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED));}
    private AppUser required(String username){AppUser u=viewer(username);if(u==null)throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);return u;}
    private boolean admin(AppUser u){return u!=null&&u.getRole()==Role.ADMIN;}
    private boolean owner(AppUser u,Modification m){return u!=null&&u.getId().equals(m.getAuthor().getId());}
    private boolean manage(AppUser u,Modification m){return admin(u)||owner(u,m);}
    private boolean own(AppUser a,AppUser b){return a!=null&&a.getId().equals(b.getId());}
    private void check(boolean allowed){if(!allowed)throw new ResponseStatusException(HttpStatus.FORBIDDEN);}
    private String text(String raw,int max){String s=raw==null?"":raw.strip();if(s.isBlank()||s.length()>max)throw new IllegalArgumentException("Введите текст длиной от 1 до "+max+" символов");return s;}
    private BigDecimal total(Long modId,AppUser u){if(u==null)return BigDecimal.ZERO;BigDecimal amount=payments.sumByModificationAndDonorAndStatus(modId,u.getId(),PaymentStatus.SIMULATED_SUCCESS);return amount==null?BigDecimal.ZERO:amount;}
    private boolean allowed(DevelopmentPost p,AppUser u,boolean manager,BigDecimal paid){return manager||switch(p.getAccess()){
        case PUBLIC -> true;case REGISTERED -> u!=null;case SUPPORTERS -> u!=null&&paid.signum()>0;case MINIMUM -> u!=null&&paid.compareTo(p.getMinimumAmount())>=0;};}
    private String label(DevelopmentPost p){return switch(p.getAccess()){
        case PUBLIC -> "Доступно всем";case REGISTERED -> "Для зарегистрированных";case SUPPORTERS -> "Для поддержавших";case MINIMUM -> "Пожертвования от "+p.getMinimumAmount().toPlainString()+" ₽";};}
    @Transactional(readOnly=true)
    public Page page(Long id,String username){
        Modification m=modification(id);AppUser u=viewer(username);boolean manager=manage(u,m);BigDecimal paid=total(id,u);
        var postRows=posts.findByModificationIdOrderByCreatedAtDescIdDesc(id).stream().map(p->{boolean ok=allowed(p,u,manager,paid);return new PostRow(p.getId(),p.getTitle(),ok?p.getBody():null,label(p),ok,manager,p.getCreatedAt());}).toList();
        var commentRows=comments.findByModificationIdOrderByCreatedAtDescIdDesc(id).stream().map(c->new FeedbackRow(c.getId(),c.getUser().getId(),c.getUser().getUsername(),c.getBody(),0,admin(u)||own(u,c.getUser()),c.getCreatedAt())).toList();
        var reviewRows=reviews.findByModificationIdOrderByCreatedAtDescIdDesc(id).stream().map(r->new FeedbackRow(r.getId(),r.getUser().getId(),r.getUser().getUsername(),r.getBody(),r.getRating(),admin(u)||own(u,r.getUser()),r.getCreatedAt())).toList();
        var mine=u==null?Optional.<ModReview>empty():reviews.findByModificationIdAndUserId(id,u.getId());
        return new Page(id,m.getTitle(),u!=null,manager,u!=null&&favorites.findByModificationIdAndUserId(id,u.getId()).isPresent(),u!=null&&!owner(u,m),postRows,commentRows,reviewRows,reviewRows.stream().mapToInt(FeedbackRow::rating).average().orElse(0),reviewRows.size(),mine.map(ModReview::getRating).orElse(5),mine.map(ModReview::getBody).orElse(""));
    }
    @Transactional(readOnly=true)
    public List<FavoriteRow> favorites(String username){return favorites.findByUserIdOrderByCreatedAtDescIdDesc(required(username).getId()).stream().map(f->{var m=f.getModification();return new FavoriteRow(m.getId(),m.getTitle(),m.getGame().getName(),m.getAuthor().getUsername());}).toList();}
    @Transactional
    public void favorite(Long id,String username,boolean add){Modification m=modification(id);AppUser u=required(username);var existing=favorites.findByModificationIdAndUserId(id,u.getId());if(add){if(existing.isEmpty())favorites.saveAndFlush(new Favorite(m,u));}else existing.ifPresent(favorites::delete);}
    @Transactional
    public void publish(Long id,String username,String title,String body,PostAccess access,BigDecimal minimum){Modification m=modification(id);AppUser u=required(username);check(manage(u,m));
        if(access==null)throw new IllegalArgumentException("Выберите режим доступа");
        if(access==PostAccess.MINIMUM){if(minimum==null||minimum.compareTo(BigDecimal.ONE)<0||minimum.scale()>2||minimum.compareTo(new BigDecimal("9999999999.99"))>0)throw new IllegalArgumentException("Укажите порог от 1 до 9999999999.99 ₽ (до двух знаков после запятой)");}else minimum=BigDecimal.ZERO;
        DevelopmentPost p=new DevelopmentPost(m,u);p.setContent(text(title,150),text(body,10000),access,minimum);posts.save(p);
        for(Favorite f:favorites.findByModificationIdOrderByCreatedAtDescIdDesc(id))if(!own(u,f.getUser()))notices.save(new UserNotification(f.getUser(),"POST",id,"Новая публикация: "+m.getTitle()));
    }
    @Transactional
    public void comment(Long id,String username,String body){Modification m=modification(id);ModComment c=new ModComment(m,required(username));c.setBody(text(body,2000));comments.save(c);}
    @Transactional
    public void review(Long id,String username,int rating,String body){Modification m=modification(id);AppUser u=required(username);check(!owner(u,m));if(rating<1||rating>5)throw new IllegalArgumentException("Оценка должна быть от 1 до 5");
        ModReview r=reviews.findByModificationIdAndUserId(id,u.getId()).orElseGet(()->new ModReview(m,u));r.setContent(rating,text(body,2000));reviews.saveAndFlush(r);}
    @Transactional
    public void deletePost(Long id,Long entry,String username){Modification m=modification(id);check(manage(required(username),m));DevelopmentPost p=posts.findById(entry).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));check(p.getModification().getId().equals(id));posts.delete(p);}
    @Transactional
    public void deleteComment(Long id,Long entry,String username){AppUser u=required(username);ModComment c=comments.findById(entry).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));check(c.getModification().getId().equals(id)&&(admin(u)||own(u,c.getUser())));comments.delete(c);}
    @Transactional
    public void deleteReview(Long id,Long entry,String username){AppUser u=required(username);ModReview r=reviews.findById(entry).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));check(r.getModification().getId().equals(id)&&(admin(u)||own(u,r.getUser())));reviews.delete(r);}
}
