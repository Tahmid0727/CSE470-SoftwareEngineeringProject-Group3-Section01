package com.isp.repository;

import com.isp.entity.SupportTicket;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.isp.entity.SupportTicket.TicketStatus;
import com.isp.entity.SupportTicket.TicketPriority;
import java.util.List;
import java.util.Optional;

public interface SupportTicketRepository extends JpaRepository<SupportTicket, Long>,
        JpaSpecificationExecutor<SupportTicket> {
    long countByStatus(TicketStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select ticket from SupportTicket ticket where ticket.id = :id")
    Optional<SupportTicket> findByIdForUpdate(@Param("id") Long id);

    @Modifying
    @Query(value = "insert into automatic_assignment_lock (id) values (1) on duplicate key update id = id",
            nativeQuery = true)
    void lockAutomaticAssignment();

    @Override
    @EntityGraph(attributePaths = {"customer", "assignedTechnician"})
    List<SupportTicket> findAll(Specification<SupportTicket> specification, Sort sort);

    @EntityGraph(attributePaths = {"customer", "assignedTechnician"})
    List<SupportTicket> findAllByStatus(TicketStatus status);

    @Query("""
            select technician.id as technicianId, technician.fullName as fullName, technician.email as email,
                   count(ticket.id) as activeCount,
                   sum(case when ticket.priorityConfirmed = true and ticket.priority in :urgentPriorities
                            then 1 else 0 end) as urgentCount
            from User technician
            left join SupportTicket ticket on ticket.assignedTechnician = technician
                                          and ticket.status in :activeStatuses
            where technician.role = :role and technician.active = true
            group by technician.id, technician.fullName, technician.email
            order by technician.fullName, technician.id
            """)
    List<TechnicianWorkload> findTechnicianWorkload(@Param("role") String role,
            @Param("activeStatuses") List<TicketStatus> activeStatuses,
            @Param("urgentPriorities") List<TicketPriority> urgentPriorities);

    interface TechnicianWorkload {
        Long getTechnicianId();
        String getFullName();
        String getEmail();
        long getActiveCount();
        long getUrgentCount();
    }

    @Override
    @EntityGraph(attributePaths = {"customer", "assignedTechnician", "escalatedBy",
            "reopenRequestedBy", "reopenReviewedBy"})
    Optional<SupportTicket> findById(Long id);

    @EntityGraph(attributePaths = "assignedTechnician")
    Optional<SupportTicket> findByIdAndCustomerId(Long id, Long customerId);
}
