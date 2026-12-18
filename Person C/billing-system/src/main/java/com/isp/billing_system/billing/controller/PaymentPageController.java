package com.isp.billing_system.billing.controller;

import com.isp.billing_system.billing.entity.Invoice;
import com.isp.billing_system.billing.entity.Payment;
import com.isp.billing_system.billing.service.InvoiceService;
import com.isp.billing_system.billing.service.PaymentService;
import com.isp.billing_system.security.CurrentUserContext;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class PaymentPageController {

    private final PaymentService paymentService;
    private final InvoiceService invoiceService;
    private final CurrentUserContext userContext;

    public PaymentPageController(PaymentService paymentService,
                                 InvoiceService invoiceService,
                                 CurrentUserContext userContext) {
        this.paymentService = paymentService;
        this.invoiceService = invoiceService;
        this.userContext = userContext;
    }

    @GetMapping("/payment/{invoiceId}")
    public String showPaymentPage(@PathVariable Long invoiceId, Model model) {
        Invoice invoice = paymentService.getInvoiceForPayment(invoiceId);
        model.addAttribute("invoiceId", invoiceId);
        model.addAttribute("invoice", invoice);
        return "payment";
    }

    @PostMapping("/payment/process")
    public String processPayment(@RequestParam Long invoiceId,
                                 @RequestParam String paymentMethod,
                                 HttpSession session,
                                 Model model,
                                 RedirectAttributes redirectAttributes) {
        try {
            Invoice invoice = invoiceService.getInvoiceById(invoiceId);
            if (!userContext.isAdmin(session)
                    && !userContext.getCustomerId(session).equals(invoice.getCustomerId())) {
                redirectAttributes.addFlashAttribute("errorMessage", "Access denied: You can only pay your own invoices.");
                return "redirect:/billing/my";
            }

            Payment payment = paymentService.makePayment(invoiceId, paymentMethod);
            model.addAttribute("message", "Payment processed successfully! Service status is active.");
            model.addAttribute("payment", payment);
            model.addAttribute("invoiceId", invoiceId);
            return "payment-result";
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/payment/" + invoiceId;
        }
    }

    @GetMapping("/payment-history/{invoiceId}")
    public String showPaymentHistory(@PathVariable Long invoiceId, Model model) {
        Invoice invoice = paymentService.getInvoiceForPayment(invoiceId);
        List<Payment> payments = paymentService.getPaymentHistory(invoiceId);

        model.addAttribute("invoiceId", invoiceId);
        model.addAttribute("customerId", invoice.getCustomerId());
        model.addAttribute("invoice", invoice);
        model.addAttribute("payments", payments);

        return "payment-history";
    }
}