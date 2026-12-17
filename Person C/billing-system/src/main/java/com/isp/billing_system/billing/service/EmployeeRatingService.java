package com.isp.billing_system.billing.service;

import com.isp.billing_system.billing.entity.EmployeeRating;
import com.isp.billing_system.billing.repository.EmployeeRatingRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class EmployeeRatingService {

    private final EmployeeRatingRepository ratingRepository;

    public EmployeeRatingService(EmployeeRatingRepository ratingRepository) {
        this.ratingRepository = ratingRepository;
    }

    public EmployeeRating submitRating(Long customerId, Long technicianId, String technicianName,
                                       Long ticketId, int rating, String feedback) {
        if (rating < 1 || rating > 5) {
            throw new IllegalArgumentException("Rating must be between 1 and 5");
        }
        EmployeeRating empRating = new EmployeeRating();
        empRating.setCustomerId(customerId);
        empRating.setTechnicianId(technicianId);
        empRating.setTechnicianName(technicianName);
        empRating.setTicketId(ticketId);
        empRating.setRating(rating);
        empRating.setFeedback(feedback);
        empRating.setCreatedAt(LocalDateTime.now());
        return ratingRepository.save(empRating);
    }

    public List<EmployeeRating> getAllRatings() {
        return ratingRepository.findAllByOrderByCreatedAtDesc();
    }
}