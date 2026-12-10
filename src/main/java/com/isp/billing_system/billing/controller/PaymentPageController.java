package com.isp.billing_system.billing.controller;

import com.isp.billing_system.billing.entity.Invoice;
import com.isp.billing_system.billing.entity.Payment;
import com.isp.billing_system.billing.service.PaymentService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
public class PaymentPageController {

    private final PaymentService paymentService;

    public PaymentPageController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping("/payment/{invoiceId}")
    public String showPaymentPage(@PathVariable Long invoiceId, Model model) {
        Invoice invoice = paymentService.getInvoiceForPayment(invoiceId);
        model.addAttribute("invoiceId", invoiceId);
        model.addAttribute("invoice", invoice);
        return "payment";
    }

    @GetMapping("/payment-history/{invoiceId}")
    public String showPaymentHistory(@PathVariable Long invoiceId, Model model) {
        Invoice invoice = paymentService.getInvoiceForPayment(invoiceId);
        List<Payment> payments = paymentService.getPaymentHistory(invoiceId);

        model.addAttribute("invoiceId", invoiceId);
        model.addAttribute("invoice", invoice);
        model.addAttribute("payments", payments);

        return "payment-history";
    }
}