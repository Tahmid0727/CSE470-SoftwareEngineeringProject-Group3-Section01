
package com.isp.billing_system.billing.controller;

import com.isp.billing_system.billing.entity.Invoice;
import com.isp.billing_system.billing.service.InvoiceService;

import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/invoices")
public class InvoiceController {

    private final InvoiceService invoiceService;

    public InvoiceController(InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    // Generate invoice
    @PostMapping("/generate")
    public Invoice generateInvoice(
            @RequestParam Long customerId,
            @RequestParam Long subscriptionId,
            @RequestParam BigDecimal amount,
            @RequestParam LocalDate billingPeriodStart,
            @RequestParam LocalDate billingPeriodEnd) {

        return invoiceService.generateInvoice(
                customerId,
                subscriptionId,
                amount,
                billingPeriodStart,
                billingPeriodEnd);
    }

    // Get all invoices
    @GetMapping
    public List<Invoice> getAllInvoices() {
        return invoiceService.getAllInvoices();
    }

    // Get customer invoices
    @GetMapping("/customer/{customerId}")
    public List<Invoice> getCustomerInvoices(@PathVariable Long customerId) {
        return invoiceService.getCustomerInvoices(customerId);
    }

    // Get invoice by ID
    @GetMapping("/{invoiceId}")
    public Invoice getInvoiceById(@PathVariable Long invoiceId) {
        return invoiceService.getInvoiceById(invoiceId);
    }
}
