

package com.isp.billing_system.billing.controller;

import com.isp.billing_system.billing.service.InvoiceService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;

@Controller
public class InvoicePageController {

    private final InvoiceService invoiceService;

    public InvoicePageController(InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    @GetMapping("/invoices/new")
    public String showInvoiceForm() {
        return "generate-invoice";
    }

    @PostMapping("/invoices/generate")
    public String generateInvoice(
            @RequestParam("customerId") Long customerId,
            @RequestParam("subscriptionId") Long subscriptionId,
            @RequestParam("amount") BigDecimal amount,
            @RequestParam("billingPeriodStart") LocalDate billingPeriodStart,
            @RequestParam("billingPeriodEnd") LocalDate billingPeriodEnd,
            RedirectAttributes redirectAttributes) {

        invoiceService.generateInvoice(
                customerId,
                subscriptionId,
                amount,
                billingPeriodStart,
                billingPeriodEnd
        );

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Invoice generated successfully!"
        );

        return "redirect:/invoices/new";
    }
}
