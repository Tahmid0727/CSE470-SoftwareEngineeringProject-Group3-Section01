package com.isp.billing_system.controller;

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

    private final CurrentUserContext userContext;

    public SessionAuthController(CurrentUserContext userContext) {
        this.userContext = userContext;
    }

    @GetMapping("/login")
    public String loginPage(HttpSession session, Model model) {
        model.addAttribute("activeRole", userContext.getRole(session));
        model.addAttribute("activeCustomerId", userContext.getCustomerId(session));
        return "LoginPage";
    }

    @PostMapping("/login")
    public String handleLogin(@RequestParam String email,
                              @RequestParam String password,
                              HttpSession session,
                              RedirectAttributes redirectAttributes) {
        String normalized = email.trim().toLowerCase();

        if ("admin@isp.com".equals(normalized) && "admin123".equals(password)) {
            userContext.loginAsAdmin(session, "ISP Administrator");
            redirectAttributes.addFlashAttribute("successMessage", "Logged in as ISP Administrator.");
            return "redirect:/admin/overdue";
        } else if ("customer1@isp.com".equals(normalized) && "1234".equals(password)) {
            userContext.loginAsCustomer(session, 1L, "Customer #1 (Arif Rahman)");
            redirectAttributes.addFlashAttribute("successMessage", "Logged in as Customer #1.");
            return "redirect:/billing/my";
        } else if ("customer2@isp.com".equals(normalized) && "1234".equals(password)) {
            userContext.loginAsCustomer(session, 2L, "Customer #2 (Nusrat Jahan)");
            redirectAttributes.addFlashAttribute("successMessage", "Logged in as Customer #2.");
            return "redirect:/billing/my";
        }

        redirectAttributes.addFlashAttribute("errorMessage", "Invalid email or password. Use the demo accounts listed below.");
        return "redirect:/login";
    }

    // Quick 1-click switch for demo/viva testing
    @PostMapping("/switch-role")
    public String switchRole(@RequestParam String role,
                             @RequestParam(defaultValue = "1") Long customerId,
                             HttpSession session,
                             RedirectAttributes redirectAttributes) {
        if ("ADMIN".equalsIgnoreCase(role)) {
            userContext.loginAsAdmin(session, "ISP Administrator");
            redirectAttributes.addFlashAttribute("successMessage", "Switched to Administrator View.");
            return "redirect:/admin/overdue";
        } else {
            String label = (customerId == 2L)
                    ? "Customer #2 (Nusrat Jahan)"
                    : "Customer #" + customerId;
            userContext.loginAsCustomer(session, customerId, label);
            redirectAttributes.addFlashAttribute("successMessage", "Switched to " + label + ".");
            return "redirect:/billing/my";
        }
    }

    @GetMapping("/logout")
    public String logout(HttpSession session, RedirectAttributes redirectAttributes) {
        session.invalidate();
        redirectAttributes.addFlashAttribute("successMessage", "You have been logged out.");
        return "redirect:/login";
    }
}
