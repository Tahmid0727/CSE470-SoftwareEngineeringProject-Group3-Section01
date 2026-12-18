package com.isp.billing_system.billing.service;

import com.isp.billing_system.billing.entity.Invoice;
import com.isp.billing_system.billing.entity.InvoiceStatus;
import com.isp.billing_system.billing.repository.InvoiceRepository;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;

    public InvoiceService(InvoiceRepository invoiceRepository) {
        this.invoiceRepository = invoiceRepository;
    }

    // Generate a new invoice
    public Invoice generateInvoice(
            Long customerId,
            Long subscriptionId,
            BigDecimal amount,
            LocalDate billingPeriodStart,
            LocalDate billingPeriodEnd) {

        Invoice invoice = new Invoice();

        invoice.setCustomerId(customerId);
        invoice.setSubscriptionId(subscriptionId);

        invoice.setBillingPeriodStart(billingPeriodStart);
        invoice.setBillingPeriodEnd(billingPeriodEnd);

        invoice.setIssueDate(LocalDate.now());
        invoice.setDueDate(billingPeriodEnd != null ? billingPeriodEnd : LocalDate.now().plusDays(15));

        invoice.setAmount(amount);
        invoice.setDiscountApplied(BigDecimal.ZERO);
        invoice.setStatus(InvoiceStatus.UNPAID);
        invoice.setCreatedAt(LocalDateTime.now());

        return invoiceRepository.save(invoice);
    }

    // Get all invoices
    public List<Invoice> getAllInvoices() {
        return invoiceRepository.findAll();
    }

    // Get invoices for a specific customer
    public List<Invoice> getCustomerInvoices(Long customerId) {
        return invoiceRepository.findByCustomerId(customerId);
    }

    // Get a single invoice
    public Invoice getInvoiceById(Long invoiceId) {
        return invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new RuntimeException("Invoice not found"));
    }

    // Calculate total outstanding balance (UNPAID + OVERDUE) for F16
    public BigDecimal calculateOutstandingBalance(Long customerId) {
        List<Invoice> unpaidInvoices = invoiceRepository.findByCustomerIdAndStatusIn(
                customerId, List.of(InvoiceStatus.UNPAID, InvoiceStatus.OVERDUE));
        return unpaidInvoices.stream()
                .map(Invoice::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}