
package com.isp.repository;

import com.isp.entity.SupportTicket;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SupportTicketRepository extends JpaRepository<SupportTicket, Long> {

    long countByStatus(String status);

}
