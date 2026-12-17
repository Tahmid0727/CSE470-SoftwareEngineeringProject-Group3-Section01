package com.isp.billing_system.billing.service;

import com.isp.billing_system.billing.entity.Discount;
import com.isp.billing_system.billing.entity.Invoice;
import com.isp.billing_system.billing.entity.InvoiceStatus;
import com.isp.billing_system.billing.entity.Referral;
import com.isp.billing_system.billing.repository.DiscountRepository;
import com.isp.billing_system.billing.repository.InvoiceRepository;
import com.isp.billing_system.billing.repository.ReferralRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class ReferralService {

    private static final BigDecimal DEFAULT_REFERRAL_DISCOUNT = new BigDecimal("300.00");

    private final ReferralRepository referralRepository;
    private final DiscountRepository discountRepository;
    private final InvoiceRepository invoiceRepository;

    public ReferralService(ReferralRepository referralRepository,
                           DiscountRepository discountRepository,
                           InvoiceRepository invoiceRepository) {
        this.referralRepository = referralRepository;
        this.discountRepository = discountRepository;
        this.invoiceRepository = invoiceRepository;
    }

    public List<Referral> getAllReferrals() {
        return referralRepository.findAll();
    }

    public List<Referral> getCustomerReferrals(Long customerId) {
        return referralRepository.findByReferrerCustomerId(customerId);
    }

    public List<Discount> getAvailableDiscounts(Long customerId) {
        return discountRepository.findByCustomerIdAndRedeemedFalse(customerId);
    }

    @Transactional
    public Referral createReferral(Long referrerCustomerId, String referredEmail) {
        if (referredEmail == null || referredEmail.isBlank()) {
            throw new RuntimeException("Referred email address is required.");
        }

        String generatedCode = "ISP-" + referrerCustomerId + "-"
                + UUID.randomUUID().toString().substring(0, 6).toUpperCase();

        Referral referral = new Referral();
        referral.setReferrerCustomerId(referrerCustomerId);
        referral.setReferredEmail(referredEmail.trim());
        referral.setReferralCode(generatedCode);
        referral.setStatus("PENDING");
        referral.setCreatedAt(LocalDateTime.now());
        return referralRepository.save(referral);
    }

    @Transactional
    public Discount approveReferralAndGrantDiscount(Long referralId) {
        Referral referral = referralRepository.findById(referralId)
                .orElseThrow(() -> new RuntimeException("Referral not found with ID: " + referralId));

        if ("COMPLETED".equalsIgnoreCase(referral.getStatus())) {
            throw new RuntimeException("This referral has already been verified and rewarded.");
        }

        referral.setStatus("COMPLETED");
        referralRepository.save(referral);

        Discount discount = new Discount();
        discount.setCustomerId(referral.getReferrerCustomerId());
        discount.setPromoCode("DISC-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        discount.setDiscountAmount(DEFAULT_REFERRAL_DISCOUNT);
        discount.setRedeemed(false);

        return discountRepository.save(discount);
    }

    @Transactional
    public Invoice applyDiscountToInvoice(Long discountId, Long invoiceId) {
        Discount discount = discountRepository.findById(discountId)
                .orElseThrow(() -> new RuntimeException("Discount voucher not found."));

        if (discount.isRedeemed()) {
            throw new RuntimeException("This discount code has already been redeemed.");
        }

        Invoice invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new RuntimeException("Invoice not found."));

        if (!invoice.getCustomerId().equals(discount.getCustomerId())) {
            throw new RuntimeException("This discount belongs to a different customer.");
        }
        if (invoice.getStatus() == InvoiceStatus.PAID) {
            throw new RuntimeException("Cannot apply a discount to an already paid invoice.");
        }

        BigDecimal discountValue = discount.getDiscountAmount();
        BigDecimal updatedAmount = invoice.getAmount().subtract(discountValue);
        if (updatedAmount.compareTo(BigDecimal.ZERO) < 0) {
            updatedAmount = BigDecimal.ZERO;
        }
        invoice.setAmount(updatedAmount);

        BigDecimal existingDiscount = invoice.getDiscountApplied() != null
                ? invoice.getDiscountApplied()
                : BigDecimal.ZERO;
        invoice.setDiscountApplied(existingDiscount.add(discountValue));

        if (updatedAmount.compareTo(BigDecimal.ZERO) == 0) {
            invoice.setStatus(InvoiceStatus.PAID);
        }

        discount.setRedeemed(true);
        discountRepository.save(discount);
        return invoiceRepository.save(invoice);
    }
}