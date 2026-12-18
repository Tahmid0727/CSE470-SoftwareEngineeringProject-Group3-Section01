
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

@Controller
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;
    private final InvoiceService invoiceService;
    private final CurrentUserContext userContext;

    public PaymentController(PaymentService paymentService,
                             InvoiceService invoiceService,
                             CurrentUserContext userContext) {
        this.paymentService = paymentService;
        this.invoiceService = invoiceService;
        this.userContext = userContext;
    }

    @PostMapping("/{invoiceId}")
    public String makePayment(
            @PathVariable Long invoiceId,
            @RequestParam String paymentMethod,
            HttpSession session,
            Model model) {

        try {
            Invoice invoice = invoiceService.getInvoiceById(invoiceId);
            if (!userContext.isAdmin(session)
                    && !userContext.getCustomerId(session).equals(invoice.getCustomerId())) {
                model.addAttribute("message", "Access denied: You can only pay your own invoices.");
                model.addAttribute("invoiceId", invoiceId);
                return "payment-result";
            }

            Payment payment = paymentService.makePayment(invoiceId, paymentMethod);
            model.addAttribute("message", "Payment processed successfully! Service status is active.");
            model.addAttribute("payment", payment);
            model.addAttribute("invoiceId", invoiceId);

        } catch (RuntimeException e) {
            model.addAttribute("message", e.getMessage());
            model.addAttribute("invoiceId", invoiceId);
        }

        return "payment-result";
    }
}