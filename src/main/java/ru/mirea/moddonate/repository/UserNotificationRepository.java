package ru.mirea.moddonate.repository;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import ru.mirea.moddonate.model.UserNotification;
import java.time.LocalDateTime;
import java.util.List;

public interface UserNotificationRepository extends JpaRepository<UserNotification,Long> {
    List<UserNotification> findByRecipientIdOrderByCreatedAtDescIdDesc(Long recipientId);
    long countByRecipientIdAndReadAtIsNull(Long recipientId);
    @Modifying
    @Query("update UserNotification n set n.readAt=:now where n.recipient.id=:me and n.readAt is null")
    int markAllRead(@Param("me") Long me,@Param("now") LocalDateTime now);
    @Modifying
    @Query("update UserNotification n set n.readAt=:now where n.recipient.id=:me and n.kind='MESSAGE' and n.targetId=:peer and n.readAt is null")
    int markMessagesRead(@Param("me") Long me,@Param("peer") Long peer,@Param("now") LocalDateTime now);
}
