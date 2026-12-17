package com.isp.billing_system.billing.repository;

import com.isp.billing_system.billing.entity.ServiceConnection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ServiceConnectionRepository extends JpaRepository<ServiceConnection, Long> {

    Optional<ServiceConnection> findByCustomerId(Long customerId);
}