package com.isp.repository;

import com.isp.entity.TicketHistory;
import com.isp.entity.TicketHistory.ActionType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface TicketHistoryRepository extends Repository<TicketHistory, Long> {
    TicketHistory save(TicketHistory entry);

    @EntityGraph(attributePaths = "actor")
    List<TicketHistory> findAllByTicketIdOrderByCreatedAtAscIdAsc(Long ticketId);

    @EntityGraph(attributePaths = "actor")
    List<TicketHistory> findAllByTicketIdAndActionTypeNotOrderByCreatedAtAscIdAsc(
            Long ticketId, ActionType excluded);

    @Query("""
            select entry.ticket.id as ticketId, max(entry.createdAt) as occurredAt
            from TicketHistory entry
            where entry.ticket.id in :ticketIds and entry.actionType != :excludedAction
            group by entry.ticket.id
            """)
    List<LatestActivity> findLatestActivityExcluding(@Param("ticketIds") Collection<Long> ticketIds,
                                                    @Param("excludedAction") ActionType excludedAction);

    interface LatestActivity {
        Long getTicketId();
        Instant getOccurredAt();
    }
}
