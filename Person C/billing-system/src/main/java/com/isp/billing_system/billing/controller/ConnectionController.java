package com.isp.billing_system.billing.controller;

import com.isp.billing_system.billing.service.OverdueManagementService;
import com.isp.billing_system.security.CurrentUserContext;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller("billingConnectionController")
@RequestMapping("/admin/overdue")
public class ConnectionController {

    private final OverdueManagementService overdueService;
    private final CurrentUserContext userContext;

    public ConnectionController(OverdueManagementService overdueService, CurrentUserContext userContext) {
        this.overdueService = overdueService;
        this.userContext = userContext;
    }

    @GetMapping
    public String viewOverdueAccounts(HttpSession session, Model model, RedirectAttributes redirectAttributes) {
        if (!userContext.isAdmin(session)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Only Administrators can manage overdue suspensions.");
            return "redirect:/billing/my";
        }
        model.addAttribute("overdueInvoices", overdueService.getOverdueInvoices());
        model.addAttribute("connections", overdueService.getAllConnections());
        return "overdue-accounts";
    }

    @PostMapping("/scan")
    public String scanOverdueInvoices(HttpSession session, RedirectAttributes redirectAttributes) {
        if (!userContext.isAdmin(session)) {
            return "redirect:/billing/my";
        }
        int flagged = overdueService.scanAndMarkOverdueInvoices();
        redirectAttributes.addFlashAttribute("statusMessage",
                "Overdue scan completed: " + flagged + " past-due invoice(s) newly marked as OVERDUE.");
        return "redirect:/admin/overdue";
    }

    @PostMapping("/suspend")
    public String suspendService(@RequestParam Long customerId,
                                 @RequestParam(defaultValue = "Overdue Payment") String reason,
                                 HttpSession session,
                                 RedirectAttributes redirectAttributes) {
        if (!userContext.isAdmin(session)) {
            return "redirect:/billing/my";
        }
        overdueService.suspendCustomerService(customerId, reason);
        redirectAttributes.addFlashAttribute("statusMessage",
                "Service suspended for Customer #" + customerId + " (" + reason + ").");
        return "redirect:/admin/overdue";
    }

    @PostMapping("/reconnect")
    public String reconnectService(@RequestParam Long customerId,
                                   HttpSession session,
                                   RedirectAttributes redirectAttributes) {
        if (!userContext.isAdmin(session)) {
            return "redirect:/billing/my";
        }
        overdueService.reconnectCustomerService(customerId);
        redirectAttributes.addFlashAttribute("statusMessage",
                "Service reconnected for Customer #" + customerId + ".");
        return "redirect:/admin/overdue";
    }
}