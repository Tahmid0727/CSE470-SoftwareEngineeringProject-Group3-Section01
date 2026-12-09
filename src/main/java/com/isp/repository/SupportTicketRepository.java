package com.isp.repository;

import com.isp.entity.SupportTicket;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface SupportTicketRepository extends JpaRepository<SupportTicket, Long> {
    List<SupportTicket> findAllByCustomerIdOrderByCreatedAtDescIdDesc(Long customerId);

    @EntityGraph(attributePaths = "customer")
    List<SupportTicket> findAllByOrderByCreatedAtDescIdDesc();

    @Override
    @EntityGraph(attributePaths = {"customer", "assignedTechnician"})
    Optional<SupportTicket> findById(Long id);

    @EntityGraph(attributePaths = "assignedTechnician")
    Optional<SupportTicket> findByIdAndCustomerId(Long id, Long customerId);
}
