package com.example.ispmanagement.service;

import com.example.ispmanagement.model.PackageStatus;
import com.example.ispmanagement.model.ServicePackage;
import com.example.ispmanagement.repository.ServicePackageRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ServicePackageService {

    private final ServicePackageRepository packageRepository;

    public ServicePackageService(ServicePackageRepository packageRepository) {
        this.packageRepository = packageRepository;
    }

    public List<ServicePackage> getAllPackages() {
        return packageRepository.findAll();
    }

    public List<ServicePackage> getActivePackages() {
        return packageRepository.findByStatus(PackageStatus.ACTIVE);
    }

    public ServicePackage getPackageById(Long id) {
        return packageRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Package not found"));
    }

    public ServicePackage createPackage(ServicePackage servicePackage) {
        servicePackage.setPackageId(null);
        return packageRepository.save(servicePackage);
    }

    public ServicePackage updatePackage(Long id, ServicePackage updatedPackage) {
        ServicePackage existingPackage = getPackageById(id);

        existingPackage.setName(updatedPackage.getName());
        existingPackage.setSpeedMbps(updatedPackage.getSpeedMbps());
        existingPackage.setMonthlyPrice(updatedPackage.getMonthlyPrice());
        existingPackage.setDescription(updatedPackage.getDescription());
        existingPackage.setStatus(updatedPackage.getStatus());

        return packageRepository.save(existingPackage);
    }

    public void deactivatePackage(Long id) {
        ServicePackage servicePackage = getPackageById(id);
        servicePackage.setStatus(PackageStatus.INACTIVE);
        packageRepository.save(servicePackage);
    }
}
