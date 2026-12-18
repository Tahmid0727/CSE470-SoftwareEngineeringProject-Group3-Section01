package com.isp.repository;

import com.isp.entity.TicketNotification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface TicketNotificationRepository extends JpaRepository<TicketNotification, Long> {
    @Query("""
            select distinct notification.ticket.id from TicketNotification notification
            where notification.recipient.id = :recipientId and notification.ticket.id in :ticketIds
                and notification.readAt is null
            """)
    List<Long> findUnreadTicketIds(@Param("recipientId") Long recipientId,
                                   @Param("ticketIds") Collection<Long> ticketIds);

    @Query("""
            select max(notification.id) from TicketNotification notification
            where notification.recipient.id = :recipientId and notification.ticket.id = :ticketId
                and notification.createdAt <= :viewedAt and notification.readAt is null
            """)
    Long findLatestUnreadId(@Param("recipientId") Long recipientId, @Param("ticketId") Long ticketId,
                            @Param("viewedAt") Instant viewedAt);

    @Modifying
    @Query("""
            update TicketNotification notification set notification.readAt = :readAt
            where notification.recipient.id = :recipientId and notification.ticket.id = :ticketId
                and notification.id <= :latestUnreadId and notification.readAt is null
            """)
    void markTicketRead(@Param("recipientId") Long recipientId, @Param("ticketId") Long ticketId,
                        @Param("latestUnreadId") Long latestUnreadId, @Param("readAt") Instant readAt);
}
