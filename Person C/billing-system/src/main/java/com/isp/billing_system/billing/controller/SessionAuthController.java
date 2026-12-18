package com.isp.billing_system.billing.controller;

import com.isp.billing_system.security.CurrentUserContext;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class SessionAuthController {

    private final CurrentUserContext currentUserContext;

    public SessionAuthController(CurrentUserContext currentUserContext) {
        this.currentUserContext = currentUserContext;
    }

    @GetMapping("/login")
    public String loginPage(HttpSession session, Model model) {
        model.addAttribute("isAdmin", currentUserContext.isAdmin(session));
        model.addAttribute("customerId", currentUserContext.getCustomerId(session));
        return "LoginPage";
    }

    @PostMapping("/login")
    public String handleLogin(@RequestParam String email,
                              @RequestParam String password,
                              HttpSession session,
                              RedirectAttributes redirectAttributes) {
        String cleanEmail = email.trim().toLowerCase();

        if ("admin@isp.com".equals(cleanEmail) && "admin123".equals(password)) {
            currentUserContext.loginAsAdmin(session, "System Administrator");
            return "redirect:/admin/invoices";
        }
        if ("customer1@isp.com".equals(cleanEmail) && "1234".equals(password)) {
            currentUserContext.loginAsCustomer(session, 1L, "Customer #1 (Arif Rahman)");
            return "redirect:/billing/my";
        }
        if ("customer2@isp.com".equals(cleanEmail) && "1234".equals(password)) {
            currentUserContext.loginAsCustomer(session, 2L, "Customer #2 (Nusrat Jahan)");
            return "redirect:/billing/my";
        }

        redirectAttributes.addFlashAttribute("errorMessage", "Invalid email or password. Use one of the demo accounts below.");
        return "redirect:/login";
    }

    @PostMapping("/switch-role")
    public String switchRole(@RequestParam String role,
                             @RequestParam(defaultValue = "1") Long customerId,
                             HttpSession session) {
        if ("ADMIN".equalsIgnoreCase(role)) {
            currentUserContext.loginAsAdmin(session, "System Administrator");
            return "redirect:/admin/invoices";
        }
        String displayName = (customerId == 1L)
                ? "Customer #1 (Arif Rahman)"
                : "Customer #" + customerId;
        currentUserContext.loginAsCustomer(session, customerId, displayName);
        return "redirect:/billing/my";
    }
}