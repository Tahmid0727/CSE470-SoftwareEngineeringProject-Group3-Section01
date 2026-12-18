
package com.isp.billing_system.billing.service;

import com.isp.billing_system.billing.entity.Invoice;
import com.isp.billing_system.billing.entity.InvoiceStatus;
import com.isp.billing_system.billing.entity.Payment;
import com.isp.billing_system.billing.repository.InvoiceRepository;
import com.isp.billing_system.billing.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final InvoiceRepository invoiceRepository;
    private final OverdueManagementService overdueManagementService;

    public PaymentService(PaymentRepository paymentRepository,
                          InvoiceRepository invoiceRepository,
                          OverdueManagementService overdueManagementService) {
        this.paymentRepository = paymentRepository;
        this.invoiceRepository = invoiceRepository;
        this.overdueManagementService = overdueManagementService;
    }

    @Transactional
    public Payment makePayment(Long invoiceId, String paymentMethod) {

        Invoice invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new RuntimeException("Invoice not found"));

        if (invoice.getStatus() == InvoiceStatus.PAID) {
            throw new RuntimeException("Invoice #" + invoiceId + " is already paid.");
        }

        Payment payment = new Payment();
        payment.setInvoice(invoice);
        payment.setAmount(invoice.getAmount());
        payment.setPaymentMethod(paymentMethod);
        payment.setStatus("SUCCESS");
        payment.setPaymentDate(LocalDateTime.now());

        invoice.setStatus(InvoiceStatus.PAID);
        invoiceRepository.save(invoice);

        Payment savedPayment = paymentRepository.save(payment);

        // If all invoices for this customer are now paid, auto-reconnect if suspended
        Long customerId = invoice.getCustomerId();
        boolean hasRemainingUnpaid = invoiceRepository.findByCustomerId(customerId).stream()
                .anyMatch(inv -> inv.getStatus() != InvoiceStatus.PAID);

        if (!hasRemainingUnpaid) {
            try {
                overdueManagementService.reconnectCustomerService(customerId);
            } catch (RuntimeException ignored) {
                // Customer has no suspension record; safe to ignore
            }
        }

        return savedPayment;
    }

    public List<Payment> getPaymentHistory(Long invoiceId) {
        return paymentRepository.findByInvoice_Id(invoiceId);
    }

    public Invoice getInvoiceForPayment(Long invoiceId) {
        return invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new RuntimeException("Invoice not found"));
    }
}