package com.isp.billing_system.billing.controller;

import com.isp.billing_system.billing.entity.Invoice;
import com.isp.billing_system.billing.entity.Payment;
import com.isp.billing_system.billing.entity.ServiceConnection;
import com.isp.billing_system.billing.repository.PaymentRepository;
import com.isp.billing_system.billing.repository.ServiceConnectionRepository;
import com.isp.billing_system.billing.service.InvoiceService;
import com.isp.billing_system.security.CurrentUserContext;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;

@Controller
@RequestMapping("/billing")
public class BillingController {

    private final InvoiceService invoiceService;
    private final PaymentRepository paymentRepository;
    private final ServiceConnectionRepository connectionRepository;
    private final CurrentUserContext userContext;

    public BillingController(InvoiceService invoiceService,
                             PaymentRepository paymentRepository,
                             ServiceConnectionRepository connectionRepository,
                             CurrentUserContext userContext) {
        this.invoiceService = invoiceService;
        this.paymentRepository = paymentRepository;
        this.connectionRepository = connectionRepository;
        this.userContext = userContext;
    }

    // Customer's own dashboard (locked to session customerId)
    @GetMapping("/my")
    public String viewMyBilling(HttpSession session, Model model) {
        if (userContext.isAdmin(session)) {
            return "redirect:/admin/invoices";
        }
        Long customerId = userContext.getCustomerId(session);
        return populateBillingModel(customerId, model);
    }

    // Customer's payment history shortcut
    @GetMapping("/my/history")
    public String viewMyPaymentHistory(HttpSession session, Model model) {
        if (userContext.isAdmin(session)) {
            return "redirect:/admin/invoices";
        }
        Long customerId = userContext.getCustomerId(session);
        return populateBillingModel(customerId, model);
    }

    // Protected route: Customers can only open their own ID; Admins can inspect any customer
    @GetMapping("/customer/{customerId}")
    public String viewCustomerBilling(@PathVariable Long customerId,
                                      HttpSession session,
                                      Model model,
                                      RedirectAttributes redirectAttributes) {
        if (!userContext.isAdmin(session) && !userContext.getCustomerId(session).equals(customerId)) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Access denied: You can only view your own billing records.");
            return "redirect:/billing/my";
        }
        return populateBillingModel(customerId, model);
    }

    private String populateBillingModel(Long customerId, Model model) {
        List<Invoice> invoices = invoiceService.getCustomerInvoices(customerId);
        BigDecimal outstandingBalance = invoiceService.calculateOutstandingBalance(customerId);
        List<Payment> payments = paymentRepository.findByInvoice_CustomerIdOrderByPaymentDateDesc(customerId);
        ServiceConnection connection = connectionRepository.findByCustomerId(customerId).orElse(null);

        model.addAttribute("customerId", customerId);
        model.addAttribute("invoices", invoices);
        model.addAttribute("outstandingBalance", outstandingBalance);
        model.addAttribute("payments", payments);
        model.addAttribute("connection", connection);
        return "billing-page";
    }
}