package com.example.ispmanagement.repository;

import com.example.ispmanagement.model.PackageStatus;
import com.example.ispmanagement.model.ServicePackage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ServicePackageRepository extends JpaRepository<ServicePackage, Long> {

    List<ServicePackage> findByStatus(PackageStatus status);
}
