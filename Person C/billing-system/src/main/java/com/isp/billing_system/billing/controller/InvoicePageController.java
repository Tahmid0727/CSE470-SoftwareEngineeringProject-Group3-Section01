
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

    @GetMapping("/")
    public String homeRedirect() {
        return "redirect:/billing/my";
    }

    @GetMapping("/invoices/generate")
    public String showGenerateInvoicePage(Model model) {
        model.addAttribute("recentInvoices", invoiceService.getAllInvoices());
        model.addAttribute("today", LocalDate.now());
        model.addAttribute("nextMonth", LocalDate.now().plusDays(30));
        return "generate-invoice";
    }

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

    @GetMapping("/invoices/{invoiceId}")
    public String viewInvoiceDetails(@PathVariable Long invoiceId, Model model) {
        Invoice invoice = invoiceService.getInvoiceById(invoiceId);
        model.addAttribute("invoice", invoice);
        return "invoice-details";
    }
}