package com.example.ispmanagement.controller;

import com.example.ispmanagement.model.ServicePackage;
import com.example.ispmanagement.service.ServicePackageService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/packages")
@CrossOrigin
public class ServicePackageController {

    private final ServicePackageService packageService;

    public ServicePackageController(ServicePackageService packageService) {
        this.packageService = packageService;
    }

    @GetMapping
    public List<ServicePackage> getAllPackages() {
        return packageService.getAllPackages();
    }

    @GetMapping("/active")
    public List<ServicePackage> getActivePackages() {
        return packageService.getActivePackages();
    }

    @GetMapping("/{id}")
    public ServicePackage getPackageById(@PathVariable Long id) {
        return packageService.getPackageById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ServicePackage createPackage(@Valid @RequestBody ServicePackage servicePackage) {
        return packageService.createPackage(servicePackage);
    }

    @PutMapping("/{id}")
    public ServicePackage updatePackage(
            @PathVariable Long id,
            @Valid @RequestBody ServicePackage servicePackage) {
        return packageService.updatePackage(id, servicePackage);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivatePackage(@PathVariable Long id) {
        packageService.deactivatePackage(id);
    }
}
