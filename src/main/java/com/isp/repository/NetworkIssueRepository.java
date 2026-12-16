package com.isp.repository;

import com.isp.entity.NetworkIssue;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NetworkIssueRepository extends JpaRepository<NetworkIssue, Long> {

    long countByStatus(String status);
}