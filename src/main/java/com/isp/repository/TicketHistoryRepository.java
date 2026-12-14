package com.isp.repository;

import com.isp.entity.TicketHistory;
import com.isp.entity.TicketHistory.ActionType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.repository.Repository;

import java.util.List;

public interface TicketHistoryRepository extends Repository<TicketHistory, Long> {
    TicketHistory save(TicketHistory entry);

    @EntityGraph(attributePaths = "actor")
    List<TicketHistory> findAllByTicketIdOrderByCreatedAtAscIdAsc(Long ticketId);

    @EntityGraph(attributePaths = "actor")
    List<TicketHistory> findAllByTicketIdAndActionTypeNotOrderByCreatedAtAscIdAsc(
            Long ticketId, ActionType excluded);
}
