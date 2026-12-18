package com.isp.controller;

import com.isp.entity.SupportTicket.TicketStatus;
import com.isp.repository.UserRepository;
import com.isp.repository.SubscriptionRepository;
import com.isp.repository.PaymentRepository;
import com.isp.repository.SupportTicketRepository;
import com.isp.repository.NetworkIssueRepository;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.math.BigDecimal;

@Controller
public class DashboardController {

    private final UserRepository userRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final PaymentRepository paymentRepository;
    private final SupportTicketRepository supportTicketRepository;
    private final NetworkIssueRepository networkIssueRepository;

    public DashboardController(UserRepository userRepository,
                               SubscriptionRepository subscriptionRepository,
                               PaymentRepository paymentRepository,
                               SupportTicketRepository supportTicketRepository,
                               NetworkIssueRepository networkIssueRepository) {

        this.userRepository = userRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.paymentRepository = paymentRepository;
        this.supportTicketRepository = supportTicketRepository;
        this.networkIssueRepository = networkIssueRepository;
    }

    @GetMapping("/admin/dashboard")
    public String dashboard(Model model) {

        long totalCustomers = userRepository.countByRole("CUSTOMER");

        long activeSubscriptions =
                subscriptionRepository.countByStatus("ACTIVE");

        BigDecimal totalRevenue =
                paymentRepository.getTotalAmountByStatus("PAID");

        long pendingPayments =
                paymentRepository.countByStatus("PENDING");

        long openTickets =
                supportTicketRepository.countByStatus(TicketStatus.OPEN);

        long networkIssues =
                networkIssueRepository.countByStatus("OPEN");

        model.addAttribute("totalCustomers", totalCustomers);
        model.addAttribute("activeSubscriptions", activeSubscriptions);
        model.addAttribute("totalRevenue", totalRevenue);
        model.addAttribute("pendingPayments", pendingPayments);
        model.addAttribute("openTickets", openTickets);
        model.addAttribute("networkIssues", networkIssues);

        return "admin/admin-dashboard";
    }
}
