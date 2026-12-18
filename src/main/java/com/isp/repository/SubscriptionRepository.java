
package com.isp.repository;

import com.isp.entity.Subscription;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubscriptionRepository extends JpaRepository<Subscription, Long> {

    long countByStatus(String status);
}
