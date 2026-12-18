package com.isp.billing_system.billing.controller;

import com.isp.billing_system.billing.entity.Invoice;
import com.isp.billing_system.billing.entity.InvoiceStatus;
import com.isp.billing_system.billing.service.InvoiceService;
import com.isp.billing_system.billing.service.ReferralService;
import com.isp.billing_system.security.CurrentUserContext;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/referrals")
public class ReferralController {

    private final ReferralService referralService;
    private final InvoiceService invoiceService;
    private final CurrentUserContext userContext;

    public ReferralController(ReferralService referralService,
                              InvoiceService invoiceService,
                              CurrentUserContext userContext) {
        this.referralService = referralService;
        this.invoiceService = invoiceService;
        this.userContext = userContext;
    }

    @GetMapping("/my")
    public String viewMyReferralPage(HttpSession session, Model model) {
        if (userContext.isAdmin(session)) {
            return "redirect:/admin/referrals";
        }
        Long customerId = userContext.getCustomerId(session);
        return populateReferralModel(customerId, model);
    }

    @GetMapping("/{customerId}")
    public String viewReferralPage(@PathVariable Long customerId,
                                   HttpSession session,
                                   Model model,
                                   RedirectAttributes redirectAttributes) {
        if (!userContext.isAdmin(session) && !userContext.getCustomerId(session).equals(customerId)) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Access denied: You can only view your own referrals and discount codes.");
            return "redirect:/referrals/my";
        }
        return populateReferralModel(customerId, model);
    }

    private String populateReferralModel(Long customerId, Model model) {
        List<Invoice> unpaidInvoices = invoiceService.getCustomerInvoices(customerId).stream()
                .filter(inv -> inv.getStatus() == InvoiceStatus.UNPAID || inv.getStatus() == InvoiceStatus.OVERDUE)
                .toList();

        model.addAttribute("customerId", customerId);
        model.addAttribute("referrals", referralService.getCustomerReferrals(customerId));
        model.addAttribute("discounts", referralService.getAvailableDiscounts(customerId));
        model.addAttribute("unpaidInvoices", unpaidInvoices);
        return "referral-page";
    }

    @PostMapping("/create")
    public String submitReferral(@RequestParam String referredEmail,
                                 HttpSession session,
                                 RedirectAttributes redirectAttributes) {
        if (userContext.isAdmin(session)) {
            return "redirect:/admin/referrals";
        }
        Long customerId = userContext.getCustomerId(session);
        try {
            referralService.createReferral(customerId, referredEmail);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Referral invite generated for " + referredEmail + "! Awaiting admin verification.");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/referrals/my";
    }

    @PostMapping("/redeem")
    public String redeemDiscount(@RequestParam Long discountId,
                                 @RequestParam Long invoiceId,
                                 HttpSession session,
                                 RedirectAttributes redirectAttributes) {
        if (userContext.isAdmin(session)) {
            return "redirect:/admin/referrals";
        }
        Long customerId = userContext.getCustomerId(session);
        try {
            Invoice invoice = invoiceService.getInvoiceById(invoiceId);
            if (!customerId.equals(invoice.getCustomerId())) {
                redirectAttributes.addFlashAttribute("errorMessage",
                        "Access denied: You can only apply discounts to your own invoices.");
                return "redirect:/referrals/my";
            }
            referralService.applyDiscountToInvoice(discountId, invoiceId);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Discount applied successfully to Invoice #" + invoiceId + "!");
            return "redirect:/billing/my";
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/referrals/my";
        }
    }
}