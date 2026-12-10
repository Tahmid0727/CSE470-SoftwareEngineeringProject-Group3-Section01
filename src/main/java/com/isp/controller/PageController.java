package com.isp.controller;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PageController {
    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/home")
    public String home(Authentication authentication, Model model) {
        model.addAttribute("showAdminDashboard", authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority())));
        model.addAttribute("showTickets", authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_CUSTOMER".equals(authority.getAuthority())));
        model.addAttribute("showAssignedTickets", authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_SUPPORT_TECHNICIAN".equals(authority.getAuthority())));
        model.addAttribute("manageTickets", authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority())
                        || "ROLE_ISP_EMPLOYEE".equals(authority.getAuthority())));
        return "home";
    }
    @GetMapping("/403")
public String accessDenied() {
    return "error/403";
}
}
