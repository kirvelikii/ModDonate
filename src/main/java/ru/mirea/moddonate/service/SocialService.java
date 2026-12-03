package ru.mirea.moddonate.service;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import ru.mirea.moddonate.model.*;
import ru.mirea.moddonate.repository.*;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class SocialService {
    private final UserRepository users;
    private final PrivateMessageRepository messages;
    private final UserNotificationRepository notices;
    private final ModificationRepository modifications;
    public SocialService(UserRepository users,PrivateMessageRepository messages,UserNotificationRepository notices,ModificationRepository modifications){
        this.users=users;this.messages=messages;this.notices=notices;this.modifications=modifications;
    }
    public record PublicUser(Long id,String username,String role) {}
    public record Profile(PublicUser user,List<PublicMod> modifications,boolean canMessage) {}
    public record PublicMod(Long id,String title,String game) {}
    public record ThreadRow(PublicUser peer,String lastMessage,LocalDateTime lastAt,long unread) {}
    public record MessageRow(String body,LocalDateTime createdAt,boolean mine,boolean read) {}
    public record Conversation(PublicUser peer,List<MessageRow> messages,long unread) {}
    public record Counts(long messages,long notices) {}
    public record NoticeRow(String text,String link,LocalDateTime createdAt,boolean read) {}
    private AppUser me(String username){return users.findByUsername(username).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED));}
    private AppUser user(Long id){return users.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Пользователь не найден"));}
    private PublicUser publicUser(AppUser u){return new PublicUser(u.getId(),u.getUsername(),u.getRole().name());}
    private AppUser peer(AppUser me,Long id){
        if(me.getId().equals(id))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Нельзя писать самому себе");
        return user(id);
    }
    @Transactional(readOnly=true)
    public List<PublicUser> directory(String q){
        String needle=q==null?"":q.strip().toLowerCase(Locale.ROOT);
        return users.findAll().stream().filter(u->u.getUsername().toLowerCase(Locale.ROOT).contains(needle))
                .sorted(Comparator.comparing(AppUser::getUsername,String.CASE_INSENSITIVE_ORDER)).map(this::publicUser).toList();
    }
    @Transactional(readOnly=true)
    public Profile profile(Long id,String viewer){
        AppUser u=user(id);
        var mods=modifications.findByAuthorId(id).stream().map(m->new PublicMod(m.getId(),m.getTitle(),m.getGame().getName())).toList();
        return new Profile(publicUser(u),mods,viewer!=null&&!viewer.equals(u.getUsername()));
    }
    @Transactional(readOnly=true)
    public List<ThreadRow> inbox(String username){
        AppUser current=me(username); Long id=current.getId();
        Map<Long,ThreadRow> rows=new LinkedHashMap<>();
        for(PrivateMessage p:messages.inbox(id)){
            boolean mine=p.getSender().getId().equals(id);
            AppUser other=mine?p.getRecipient():p.getSender();
            long unread=!mine&&p.getReadAt()==null?1:0;
            ThreadRow existing=rows.get(other.getId());
            if(existing==null)rows.put(other.getId(),new ThreadRow(publicUser(other),p.getBody(),p.getCreatedAt(),unread));
            else if(unread>0)rows.put(other.getId(),new ThreadRow(existing.peer(),existing.lastMessage(),existing.lastAt(),existing.unread()+1));
        }
        return List.copyOf(rows.values());
    }
    @Transactional(readOnly=true)
    public Conversation conversation(String username,Long peerId){
        AppUser current=me(username),other=peer(current,peerId);
        var rows=messages.conversation(current.getId(),other.getId()).stream()
                .map(p->new MessageRow(p.getBody(),p.getCreatedAt(),p.getSender().getId().equals(current.getId()),p.getReadAt()!=null)).toList();
        return new Conversation(publicUser(other),rows,rows.stream().filter(p->!p.mine()&&!p.read()).count());
    }
    @Transactional
    public void send(String username,Long peerId,String body){
        AppUser sender=me(username),recipient=peer(sender,peerId);
        String text=body==null?"":body.strip();
        if(text.isBlank()||text.length()>2000)throw new IllegalArgumentException("Сообщение должно содержать от 1 до 2000 символов");
        messages.save(new PrivateMessage(sender,recipient,text));
        notices.save(new UserNotification(recipient,"MESSAGE",sender.getId(),"Новое сообщение от "+sender.getUsername()));
    }
    @Transactional
    public void markConversationRead(String username,Long peerId){
        AppUser current=me(username),other=peer(current,peerId); LocalDateTime now=LocalDateTime.now();
        messages.markRead(current.getId(),other.getId(),now);
        notices.markMessagesRead(current.getId(),other.getId(),now);
    }
    @Transactional(readOnly=true)
    public Counts counts(String username){
        Long id=me(username).getId();
        return new Counts(messages.countByRecipientIdAndReadAtIsNull(id),notices.countByRecipientIdAndReadAtIsNull(id));
    }
    @Transactional(readOnly=true)
    public List<NoticeRow> notifications(String username){
        return notices.findByRecipientIdOrderByCreatedAtDescIdDesc(me(username).getId()).stream()
                .map(n->new NoticeRow(n.getText(),("MESSAGE".equals(n.getKind())?"/messages/":("POST".equals(n.getKind())?"/community/mods/":"/mods/"))+n.getTargetId(),n.getCreatedAt(),n.getReadAt()!=null)).toList();
    }
    @Transactional
    public void markNotificationsRead(String username){notices.markAllRead(me(username).getId(),LocalDateTime.now());}
}
