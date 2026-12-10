
package com.isp.billing_system.billing.controller;

import com.isp.billing_system.billing.entity.Invoice;
import com.isp.billing_system.billing.service.InvoiceService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;

@Controller
public class InvoicePageController {

    private final InvoiceService invoiceService;

    public InvoicePageController(InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    // Root URL redirects cleanly to Customer 1 Billing Overview
    @GetMapping("/")
    public String homeRedirect() {
        return "redirect:/billing/customer/1";
    }

    // Show Generate Invoice Page (F14)
    @GetMapping("/invoices/generate")
    public String showGenerateInvoicePage(Model model) {
        model.addAttribute("recentInvoices", invoiceService.getAllInvoices());
        return "generate-invoice";
    }

    // Handle Generate Invoice Form Submission (F14)
    @PostMapping("/invoices/generate")
    public String handleGenerateInvoice(
            @RequestParam Long customerId,
            @RequestParam Long subscriptionId,
            @RequestParam BigDecimal amount,
            @RequestParam LocalDate billingPeriodStart,
            @RequestParam LocalDate billingPeriodEnd,
            RedirectAttributes redirectAttributes) {
        try {
            if (billingPeriodEnd.isBefore(billingPeriodStart)) {
                redirectAttributes.addFlashAttribute("errorMessage", "Billing period end date cannot be before start date.");
                return "redirect:/invoices/generate";
            }
            Invoice created = invoiceService.generateInvoice(
                    customerId, subscriptionId, amount, billingPeriodStart, billingPeriodEnd);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Invoice #" + created.getId() + " generated successfully for Customer #" + customerId + "!");
            redirectAttributes.addFlashAttribute("createdInvoiceId", created.getId());
            redirectAttributes.addFlashAttribute("createdCustomerId", customerId);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error generating invoice: " + e.getMessage());
        }
        return "redirect:/invoices/generate";
    }

    // SRS InvoiceDetailsPage (F14)
    @GetMapping("/invoices/{invoiceId}")
    public String viewInvoiceDetails(@PathVariable Long invoiceId, Model model) {
        Invoice invoice = invoiceService.getInvoiceById(invoiceId);
        model.addAttribute("invoice", invoice);
        return "invoice-details";
    }
}