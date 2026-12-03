package ru.mirea.moddonate.repository;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import ru.mirea.moddonate.model.PrivateMessage;
import java.time.LocalDateTime;
import java.util.List;

public interface PrivateMessageRepository extends JpaRepository<PrivateMessage,Long> {
    @Query("""
       select p from PrivateMessage p join fetch p.sender s join fetch p.recipient r
       where s.id=:me or r.id=:me order by p.createdAt desc,p.id desc
       """)
    List<PrivateMessage> inbox(@Param("me") Long me);
    @Query("""
       select p from PrivateMessage p join fetch p.sender s join fetch p.recipient r
       where (s.id=:me and r.id=:peer) or (s.id=:peer and r.id=:me)
       order by p.createdAt asc,p.id asc
       """)
    List<PrivateMessage> conversation(@Param("me") Long me,@Param("peer") Long peer);
    long countByRecipientIdAndReadAtIsNull(Long recipientId);
    @Modifying
    @Query("update PrivateMessage p set p.readAt=:now where p.recipient.id=:me and p.sender.id=:peer and p.readAt is null")
    int markRead(@Param("me") Long me,@Param("peer") Long peer,@Param("now") LocalDateTime now);
}
