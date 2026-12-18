package com.isp.billing_system.billing.controller;

import com.isp.billing_system.billing.service.ReferralService;
import com.isp.billing_system.security.CurrentUserContext;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/referrals")
public class AdminReferralController {

    private final ReferralService referralService;
    private final CurrentUserContext userContext;

    public AdminReferralController(ReferralService referralService, CurrentUserContext userContext) {
        this.referralService = referralService;
        this.userContext = userContext;
    }

    @GetMapping
    public String viewAllReferrals(HttpSession session, Model model, RedirectAttributes redirectAttributes) {
        if (!userContext.isAdmin(session)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Only Administrators can verify referrals.");
            return "redirect:/referrals/my";
        }
        model.addAttribute("referrals", referralService.getAllReferrals());
        return "admin-referrals";
    }

    @PostMapping("/approve/{referralId}")
    public String approveReferral(@PathVariable Long referralId,
                                  HttpSession session,
                                  RedirectAttributes redirectAttributes) {
        if (!userContext.isAdmin(session)) {
            return "redirect:/referrals/my";
        }
        try {
            referralService.approveReferralAndGrantDiscount(referralId);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Referral #" + referralId + " verified! A 300 BDT discount code has been issued to the referrer.");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/referrals";
    }
}