package com.isp.billing_system.billing.controller;

import com.isp.billing_system.billing.entity.EmployeeRating;
import com.isp.billing_system.billing.service.EmployeeRatingService;
import com.isp.billing_system.security.CurrentUserContext;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class EmployeeRatingController {

    private final EmployeeRatingService ratingService;
    private final CurrentUserContext userContext;

    public EmployeeRatingController(EmployeeRatingService ratingService, CurrentUserContext userContext) {
        this.ratingService = ratingService;
        this.userContext = userContext;
    }

    @GetMapping("/employee-ratings")
    public String viewCustomerEmployeeRatingPage(HttpSession session, Model model) {
        if (userContext.isAdmin(session)) {
            return "redirect:/admin/employee-ratings";
        }
        return populateRatingModel(model);
    }

    @GetMapping("/admin/employee-ratings")
    public String viewAdminEmployeeRatingPage(HttpSession session,
                                              Model model,
                                              RedirectAttributes redirectAttributes) {
        if (!userContext.isAdmin(session)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Admin access required.");
            return "redirect:/employee-ratings";
        }
        return populateRatingModel(model);
    }

    private String populateRatingModel(Model model) {
        List<EmployeeRating> ratings = ratingService.getAllRatings();
        double averageRating = ratings.stream()
                .mapToInt(EmployeeRating::getRating)
                .average()
                .orElse(0.0);

        model.addAttribute("ratings", ratings);
        model.addAttribute("averageRating", String.format("%.1f", averageRating));
        model.addAttribute("totalRatings", ratings.size());
        return "employee-rating-page";
    }

    @PostMapping("/employee-ratings/submit")
    public String submitEmployeeRating(@RequestParam Long technicianId,
                                       @RequestParam String technicianName,
                                       @RequestParam(required = false) Long ticketId,
                                       @RequestParam int rating,
                                       @RequestParam String feedback,
                                       HttpSession session,
                                       RedirectAttributes redirectAttributes) {
        Long customerId = userContext.getCustomerId(session);
        ratingService.submitRating(customerId, technicianId, technicianName, ticketId, rating, feedback);
        redirectAttributes.addFlashAttribute("statusMessage",
                "Feedback submitted for Technician " + technicianName + "!");
        return "redirect:/employee-ratings";
    }
}