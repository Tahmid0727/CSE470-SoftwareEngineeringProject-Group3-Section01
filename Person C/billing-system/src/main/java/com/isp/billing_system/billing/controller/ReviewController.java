package com.isp.billing_system.billing.controller;

import com.isp.billing_system.billing.entity.Review;
import com.isp.billing_system.billing.service.ReviewService;
import com.isp.billing_system.security.CurrentUserContext;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class ReviewController {

    private final ReviewService reviewService;
    private final CurrentUserContext userContext;

    public ReviewController(ReviewService reviewService, CurrentUserContext userContext) {
        this.reviewService = reviewService;
        this.userContext = userContext;
    }

    // Customer view: sees only approved reviews & submits under their own session customerId
    @GetMapping("/reviews")
    public String viewCustomerReviewPage(HttpSession session, Model model) {
        if (userContext.isAdmin(session)) {
            return "redirect:/admin/reviews";
        }
        List<Review> approvedReviews = reviewService.getAllReviews().stream()
                .filter(Review::isApproved)
                .toList();

        double averageRating = approvedReviews.stream()
                .mapToInt(Review::getRating)
                .average()
                .orElse(0.0);

        model.addAttribute("reviews", approvedReviews);
        model.addAttribute("averageRating", String.format("%.1f", averageRating));
        model.addAttribute("totalApproved", approvedReviews.size());
        return "review-page";
    }

    // Admin view: sees ALL reviews (approved & hidden) with moderation controls
    @GetMapping("/admin/reviews")
    public String viewAdminReviewPage(HttpSession session, Model model, RedirectAttributes redirectAttributes) {
        if (!userContext.isAdmin(session)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Only Administrators can moderate reviews.");
            return "redirect:/reviews";
        }
        List<Review> allReviews = reviewService.getAllReviews();
        double averageRating = allReviews.stream()
                .filter(Review::isApproved)
                .mapToInt(Review::getRating)
                .average()
                .orElse(0.0);

        model.addAttribute("reviews", allReviews);
        model.addAttribute("averageRating", String.format("%.1f", averageRating));
        model.addAttribute("totalApproved", allReviews.stream().filter(Review::isApproved).count());
        return "review-page";
    }

    @PostMapping("/reviews/submit")
    public String submitReview(@RequestParam String packageName,
                               @RequestParam int rating,
                               @RequestParam String comment,
                               HttpSession session,
                               RedirectAttributes redirectAttributes) {
        Long customerId = userContext.getCustomerId(session);
        reviewService.submitReview(customerId, packageName, rating, comment);
        redirectAttributes.addFlashAttribute("statusMessage", "Thank you! Your service review has been published.");
        return "redirect:/reviews";
    }

    @PostMapping("/admin/reviews/moderate/{id}")
    public String toggleModeration(@PathVariable Long id,
                                   HttpSession session,
                                   RedirectAttributes redirectAttributes) {
        if (!userContext.isAdmin(session)) {
            return "redirect:/reviews";
        }
        reviewService.toggleApproval(id);
        redirectAttributes.addFlashAttribute("statusMessage", "Review visibility updated.");
        return "redirect:/admin/reviews";
    }

    @PostMapping("/admin/reviews/delete/{id}")
    public String deleteReview(@PathVariable Long id,
                               HttpSession session,
                               RedirectAttributes redirectAttributes) {
        if (!userContext.isAdmin(session)) {
            return "redirect:/reviews";
        }
        reviewService.deleteReview(id);
        redirectAttributes.addFlashAttribute("statusMessage", "Review deleted.");
        return "redirect:/admin/reviews";
    }
}