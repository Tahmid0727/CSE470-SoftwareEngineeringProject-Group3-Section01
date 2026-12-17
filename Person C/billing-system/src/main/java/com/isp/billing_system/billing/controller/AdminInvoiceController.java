package com.isp.billing_system.billing.controller;

import com.isp.billing_system.billing.service.InvoiceService;
import com.isp.billing_system.security.CurrentUserContext;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;

@Controller
@RequestMapping("/admin/invoices")
public class AdminInvoiceController {

    private final InvoiceService invoiceService;
    private final CurrentUserContext userContext;

    public AdminInvoiceController(InvoiceService invoiceService, CurrentUserContext userContext) {
        this.invoiceService = invoiceService;
        this.userContext = userContext;
    }

    @GetMapping
    public String adminInvoicesPage(HttpSession session, Model model, RedirectAttributes redirectAttributes) {
        if (!userContext.isAdmin(session)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Admin access required.");
            return "redirect:/billing/my";
        }
        model.addAttribute("invoices", invoiceService.getAllInvoices());
        model.addAttribute("today", LocalDate.now());
        model.addAttribute("nextMonth", LocalDate.now().plusDays(30));
        return "admin-invoices";
    }

    @PostMapping("/generate")
    public String generateInvoice(@RequestParam Long customerId,
                                  @RequestParam Long subscriptionId,
                                  @RequestParam BigDecimal amount,
                                  @RequestParam LocalDate billingPeriodStart,
                                  @RequestParam LocalDate billingPeriodEnd,
                                  HttpSession session,
                                  RedirectAttributes redirectAttributes) {
        if (!userContext.isAdmin(session)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Admin access required.");
            return "redirect:/billing/my";
        }
        invoiceService.generateInvoice(customerId, subscriptionId, amount, billingPeriodStart, billingPeriodEnd);
        redirectAttributes.addFlashAttribute("successMessage",
                "Generated new monthly invoice for Customer #" + customerId + " (" + amount + " BDT).");
        return "redirect:/admin/invoices";
    }
}