package com.isp.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "support_tickets", indexes = @Index(
        name = "idx_support_tickets_customer_created", columnList = "customer_id, created_at"))
public class SupportTicket {
    public enum TicketCategory {
        CONNECTIVITY, HARDWARE, BILLING, INSTALLATION, OTHER
    }

    public enum TicketPriority {
        LOW, MEDIUM, HIGH, CRITICAL
    }

    public enum TicketStatus {
        OPEN, RESOLVED, CLOSED
    }

    public static final int SUBJECT_MAX_LENGTH = 150;
    public static final int DESCRIPTION_MAX_LENGTH = 4000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private User customer;

    @Column(nullable = false, length = SUBJECT_MAX_LENGTH)
    private String subject;

    @Column(nullable = false, length = DESCRIPTION_MAX_LENGTH)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private TicketCategory category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private TicketPriority priority;

    // A null flag keeps existing customer-selected priorities pending staff review.
    private Boolean priorityConfirmed;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private TicketStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_technician_id")
    private User assignedTechnician;

    protected SupportTicket() {
    }

    public SupportTicket(User customer, String subject, String description,
                         TicketCategory category) {
        this.customer = customer;
        this.status = TicketStatus.OPEN;
        this.priority = TicketPriority.MEDIUM;
        updateDetails(subject, description, category);
        this.createdAt = updatedAt;
    }

    public void updateDetails(String subject, String description,
                              TicketCategory category) {
        this.subject = subject.strip();
        this.description = description.strip();
        this.category = category;
        this.updatedAt = Instant.now();
    }

    public void setStaffPriority(TicketPriority priority) {
        this.priority = Objects.requireNonNull(priority);
        this.priorityConfirmed = true;
        this.updatedAt = Instant.now();
    }

    public void setAssignedTechnician(User technician) {
        Long currentId = assignedTechnician == null ? null : assignedTechnician.getId();
        Long nextId = technician == null ? null : technician.getId();
        if (!Objects.equals(currentId, nextId)) {
            assignedTechnician = technician;
            updatedAt = Instant.now();
        }
    }

    public boolean isEditable() { return status == TicketStatus.OPEN; }
    public Long getId() { return id; }
    public User getCustomer() { return customer; }
    public String getSubject() { return subject; }
    public String getDescription() { return description; }
    public TicketCategory getCategory() { return category; }
    public TicketPriority getPriority() {
        return Boolean.TRUE.equals(priorityConfirmed) ? priority : null;
    }
    public TicketStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public User getAssignedTechnician() { return assignedTechnician; }
}
