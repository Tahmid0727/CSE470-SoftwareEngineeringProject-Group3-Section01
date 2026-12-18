package com.isp.billing_system.billing.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "referrals")
public class Referral {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long referrerCustomerId;
    private String referredEmail;
    private String referralCode;
    private String status; // PENDING, COMPLETED
    private LocalDateTime createdAt;

    public Referral() {
    }

    public Long getId() {
        return id;
    }

    public Long getReferrerCustomerId() {
        return referrerCustomerId;
    }

    public void setReferrerCustomerId(Long referrerCustomerId) {
        this.referrerCustomerId = referrerCustomerId;
    }

    public String getReferredEmail() {
        return referredEmail;
    }

    public void setReferredEmail(String referredEmail) {
        this.referredEmail = referredEmail;
    }

    public String getReferralCode() {
        return referralCode;
    }

    public void setReferralCode(String referralCode) {
        this.referralCode = referralCode;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}