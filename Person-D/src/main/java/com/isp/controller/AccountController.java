
package com.isp.controller;

import com.isp.entity.User;
import com.isp.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Set;

@Controller
public class AccountController {

    private static final Set<String> CREATABLE_ROLES =
            Set.of("CUSTOMER", "ISP_EMPLOYEE", "SUPPORT_TECHNICIAN");

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public AccountController(UserRepository users,
                             PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/accounts")
public String accounts(@RequestParam(required = false) String keyword,
                       Model model) {

    if (keyword != null && !keyword.trim().isEmpty()) {
        model.addAttribute("users",
                users.findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCase(
                        keyword, keyword));
    } else {
        model.addAttribute("users", users.findAll());
    }

    model.addAttribute("keyword", keyword);

    return "accounts";
}
    @GetMapping("/accounts/create")
    public String createAccount() {
        return "create-account";
    }

    @PostMapping("/accounts/create")
    public String saveAccount(@RequestParam String fullName,
                              @RequestParam String email,
                              @RequestParam String password,
                              @RequestParam String role,
                              @RequestParam String phone,
                              @RequestParam String address) {

        if (!CREATABLE_ROLES.contains(role)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid account role");
        }

        if (users.findByEmail(email).isPresent()) {
            return "redirect:/accounts/create?error";
        }

        User user = new User();

        user.setFullName(fullName);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(password));
        user.setRole(role);
        user.setPhone(phone);
        user.setAddress(address);
        user.setActive(true);

        users.save(user);

        return "redirect:/accounts?success";
    }

    @PostMapping("/accounts/toggle-status/{id}")
    public String toggleStatus(@PathVariable Long id) {

        User user = users.findById(id).orElseThrow();

        user.setActive(!user.isActive());

        users.save(user);

        return "redirect:/accounts";
    }

}
