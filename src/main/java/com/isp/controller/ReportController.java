
package com.isp.controller;

import com.isp.entity.*;
import com.isp.repository.*;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Controller
public class ReportController {

    private final ReportRepository reportRepository;
    private final PaymentRepository paymentRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final SupportTicketRepository supportTicketRepository;
    private final NetworkIssueRepository networkIssueRepository;
    private final UserRepository userRepository;

    public ReportController(ReportRepository reportRepository,
                            PaymentRepository paymentRepository,
                            SubscriptionRepository subscriptionRepository,
                            SupportTicketRepository supportTicketRepository,
                            NetworkIssueRepository networkIssueRepository,
                            UserRepository userRepository) {

        this.reportRepository = reportRepository;
        this.paymentRepository = paymentRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.supportTicketRepository = supportTicketRepository;
        this.networkIssueRepository = networkIssueRepository;
        this.userRepository = userRepository;
    }

    @GetMapping("/admin/reports")
    public String reports(Model model) {

        model.addAttribute("reportHistory", reportRepository.findAll());

        return "admin/reports";
    }

    @PostMapping("/admin/reports/generate")
    public String generateReport(
            @RequestParam String reportType,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            Model model) {

        LocalDate start = null;
        LocalDate end = null;

        if (startDate != null && !startDate.isEmpty()) {
            start = LocalDate.parse(startDate);
        }

        if (endDate != null && !endDate.isEmpty()) {
            end = LocalDate.parse(endDate);
        }

        List<String> headers = new ArrayList<>();
        List<Map<String, Object>> rows = new ArrayList<>();

        if (reportType.equals("Billing Report")) {

            headers.addAll(Arrays.asList(
                    "Customer", "Amount", "Status", "Payment Date"));

            for (Payment payment : paymentRepository.findAll()) {

                if (isInRange(payment.getPaymentDate(), start, end)) {

                    Map<String, Object> row = new LinkedHashMap<>();

                    row.put("Customer", payment.getCustomer().getFullName());
                    row.put("Amount", payment.getAmount());
                    row.put("Status", payment.getStatus());
                    row.put("Payment Date", payment.getPaymentDate());

                    rows.add(row);
                }
            }
        }

        else if (reportType.equals("Revenue Report")) {

            headers.addAll(Arrays.asList(
                    "Customer", "Amount", "Payment Date"));

            for (Payment payment : paymentRepository.findAll()) {

                if ("PAID".equals(payment.getStatus())
                        && isInRange(payment.getPaymentDate(), start, end)) {

                    Map<String, Object> row = new LinkedHashMap<>();

                    row.put("Customer", payment.getCustomer().getFullName());
                    row.put("Amount", payment.getAmount());
                    row.put("Payment Date", payment.getPaymentDate());

                    rows.add(row);
                }
            }
        }

        else if (reportType.equals("Customer Subscription Report")) {

            headers.addAll(Arrays.asList(
                    "Customer", "Plan", "Monthly Price", "Status"));

            for (Subscription subscription : subscriptionRepository.findAll()) {

                if (isInRange(subscription.getStartDate(), start, end)) {

                    Map<String, Object> row = new LinkedHashMap<>();

                    row.put("Customer", subscription.getCustomer().getFullName());
                    row.put("Plan", subscription.getPlanName());
                    row.put("Monthly Price", subscription.getMonthlyPrice());
                    row.put("Status", subscription.getStatus());

                    rows.add(row);
                }
            }
        }

        else if (reportType.equals("Ticket Resolution Report")) {

            headers.addAll(Arrays.asList(
                    "Subject", "Status", "Created Date",
                    "Resolved Date", "Resolution Days"));

            for (SupportTicket ticket : supportTicketRepository.findAll()) {

                if (ticket.getResolvedDate() != null
                        && ticket.getCreatedDate() != null
                        && isInRange(ticket.getResolvedDate(), start, end)) {

                    Map<String, Object> row = new LinkedHashMap<>();

                    row.put("Subject", ticket.getSubject());
                    row.put("Status", ticket.getStatus());
                    row.put("Created Date", ticket.getCreatedDate());
                    row.put("Resolved Date", ticket.getResolvedDate());

                    long days = ChronoUnit.DAYS.between(
                            ticket.getCreatedDate(),
                            ticket.getResolvedDate());

                    row.put("Resolution Days", days);

                    rows.add(row);
                }
            }
        }

        else if (reportType.equals("Technician Workload Report")) {

            headers.addAll(Arrays.asList(
                    "Technician", "Assigned Tickets"));

            for (User technician : userRepository.findAll()) {

                if ("SUPPORT_TECHNICIAN".equals(technician.getRole())) {

                    long count = 0;

                    for (SupportTicket ticket : supportTicketRepository.findAll()) {

                        if (ticket.getAssignedTechnician() != null
                                && ticket.getAssignedTechnician().getId()
                                .equals(technician.getId())
                                && isInRange(ticket.getCreatedDate(), start, end)) {

                            count++;
                        }
                    }

                    Map<String, Object> row = new LinkedHashMap<>();

                    row.put("Technician", technician.getFullName());
                    row.put("Assigned Tickets", count);

                    rows.add(row);
                }
            }
        }

        else if (reportType.equals("Service Performance Report")) {

            headers.addAll(Arrays.asList("Metric", "Total"));

            long totalCustomers = userRepository.countByRole("CUSTOMER");

            long activeSubscriptions =
                    subscriptionRepository.countByStatus("ACTIVE");

            long openTickets =
                    supportTicketRepository.countByStatus("OPEN");

            long openIssues =
                    networkIssueRepository.countByStatus("OPEN");

            addSummaryRow(rows, "Total Customers", totalCustomers);
            addSummaryRow(rows, "Active Subscriptions", activeSubscriptions);
            addSummaryRow(rows, "Open Support Tickets", openTickets);
            addSummaryRow(rows, "Open Network Issues", openIssues);
        }

        else {
            return "redirect:/admin/reports";
        }

        Report report = new Report(reportType, LocalDateTime.now());

        reportRepository.save(report);

        model.addAttribute("reportType", reportType);
        model.addAttribute("headers", headers);
        model.addAttribute("rows", rows);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        model.addAttribute("reportHistory", reportRepository.findAll());

        return "admin/reports";
    }

    private boolean isInRange(LocalDate date,
                              LocalDate start,
                              LocalDate end) {

        if (date == null) {
            return false;
        }

        if (start != null && date.isBefore(start)) {
            return false;
        }

        if (end != null && date.isAfter(end)) {
            return false;
        }

        return true;
    }

    private void addSummaryRow(List<Map<String, Object>> rows,
                               String metric,
                               long total) {

        Map<String, Object> row = new LinkedHashMap<>();

        row.put("Metric", metric);
        row.put("Total", total);

        rows.add(row);
    }
}
