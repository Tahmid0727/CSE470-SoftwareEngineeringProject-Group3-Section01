
package com.isp.controller;

import com.isp.entity.User;
import com.isp.repository.UserRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;

@Controller
public class ProfileController {

    private final UserRepository users;

    public ProfileController(UserRepository users) {
        this.users = users;
    }

    @GetMapping("/profile")
    public String profile(Principal principal, Model model) {

        User user = users.findByEmail(principal.getName()).orElseThrow();

        model.addAttribute("user", user);

        return "profile";
    }

    @PostMapping("/profile")
    public String updateProfile(Principal principal,
                                @RequestParam String fullName,
                                @RequestParam String phone,
                                @RequestParam String address) {

        User user = users.findByEmail(principal.getName()).orElseThrow();

        user.setFullName(fullName);
        user.setPhone(phone);
        user.setAddress(address);

        users.save(user);

        return "redirect:/profile?success";
    }
}
