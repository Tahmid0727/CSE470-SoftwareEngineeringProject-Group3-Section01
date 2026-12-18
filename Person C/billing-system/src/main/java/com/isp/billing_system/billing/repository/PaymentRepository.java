
package com.isp.billing_system.billing.repository;

import com.isp.billing_system.billing.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    List<Payment> findByInvoice_Id(Long invoiceId);

    List<Payment> findByInvoice_CustomerIdOrderByPaymentDateDesc(Long customerId);
}
