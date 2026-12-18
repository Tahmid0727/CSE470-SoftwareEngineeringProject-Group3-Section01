package com.isp.billing_system.billing.service;

import com.isp.billing_system.billing.entity.ConnectionStatus;
import com.isp.billing_system.billing.entity.Invoice;
import com.isp.billing_system.billing.entity.InvoiceStatus;
import com.isp.billing_system.billing.entity.ServiceConnection;
import com.isp.billing_system.billing.repository.InvoiceRepository;
import com.isp.billing_system.billing.repository.ServiceConnectionRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class OverdueManagementService {

    private final InvoiceRepository invoiceRepository;
    private final ServiceConnectionRepository connectionRepository;

    public OverdueManagementService(InvoiceRepository invoiceRepository,
                                    ServiceConnectionRepository connectionRepository) {
        this.invoiceRepository = invoiceRepository;
        this.connectionRepository = connectionRepository;
    }

    // Scan UNPAID invoices past due date and mark them OVERDUE
    public int scanAndMarkOverdueInvoices() {
        List<Invoice> pastDue = invoiceRepository.findByStatusAndDueDateBefore(
                InvoiceStatus.UNPAID, LocalDate.now());
        for (Invoice inv : pastDue) {
            inv.setStatus(InvoiceStatus.OVERDUE);
            invoiceRepository.save(inv);
        }
        return pastDue.size();
    }

    public List<Invoice> getOverdueInvoices() {
        return invoiceRepository.findByStatus(InvoiceStatus.OVERDUE);
    }

    public List<ServiceConnection> getAllConnections() {
        return connectionRepository.findAll();
    }

    // Admin suspends service due to overdue payment
    public void suspendCustomerService(Long customerId, String reason) {
        ServiceConnection conn = connectionRepository.findByCustomerId(customerId)
                .orElseGet(() -> {
                    ServiceConnection newConn = new ServiceConnection();
                    newConn.setCustomerId(customerId);
                    newConn.setSubscriptionId(1L);
                    return newConn;
                });
        conn.setStatus(ConnectionStatus.SUSPENDED);
        conn.setStatusReason(reason);
        conn.setLastUpdated(LocalDateTime.now());
        connectionRepository.save(conn);
    }

    // Admin reconnects service once payment is resolved
    public void reconnectCustomerService(Long customerId) {
        ServiceConnection conn = connectionRepository.findByCustomerId(customerId)
                .orElseThrow(() -> new RuntimeException("Connection record not found for customer: " + customerId));
        conn.setStatus(ConnectionStatus.ACTIVE);
        conn.setStatusReason("Reconnected after payment clearance");
        conn.setLastUpdated(LocalDateTime.now());
        connectionRepository.save(conn);
    }
}