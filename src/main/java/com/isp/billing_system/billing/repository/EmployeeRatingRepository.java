package com.isp.billing_system.billing.repository;

import com.isp.billing_system.billing.entity.EmployeeRating;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EmployeeRatingRepository extends JpaRepository<EmployeeRating, Long> {

    List<EmployeeRating> findByTechnicianId(Long technicianId);

    List<EmployeeRating> findAllByOrderByCreatedAtDesc();
}