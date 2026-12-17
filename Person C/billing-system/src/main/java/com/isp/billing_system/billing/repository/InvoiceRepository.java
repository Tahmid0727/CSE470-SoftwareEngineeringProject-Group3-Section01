
package com.isp.billing_system.billing.repository;

import com.isp.billing_system.billing.entity.Invoice;
import com.isp.billing_system.billing.entity.InvoiceStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    List<Invoice> findByCustomerId(Long customerId);

    List<Invoice> findByStatus(InvoiceStatus status);

    List<Invoice> findByCustomerIdAndStatus(Long customerId, InvoiceStatus status);

    List<Invoice> findByCustomerIdAndStatusIn(Long customerId, List<InvoiceStatus> statuses);

    List<Invoice> findByStatusAndDueDateBefore(InvoiceStatus status, LocalDate date);
}