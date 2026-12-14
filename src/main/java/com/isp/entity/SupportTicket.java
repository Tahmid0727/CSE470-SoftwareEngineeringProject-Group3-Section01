package com.isp.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.List;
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
        OPEN, RESOLVED, CLOSED, IN_PROGRESS, ESCALATED
    }

    public enum ReopenState {
        PENDING, APPROVED, REJECTED
    }

    public static final int SUBJECT_MAX_LENGTH = 150;
    public static final int DESCRIPTION_MAX_LENGTH = 4000;
    public static final int RESOLUTION_MAX_LENGTH = 4000;
    public static final int WORKFLOW_REASON_MAX_LENGTH = 2000;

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

    @Column(length = RESOLUTION_MAX_LENGTH)
    private String resolutionDescription;

    private Instant resolvedAt;

    @Column(length = WORKFLOW_REASON_MAX_LENGTH)
    private String escalationReason;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "escalated_by_id")
    private User escalatedBy;

    private Instant escalatedAt;

    @Enumerated(EnumType.STRING)
    private ReopenState reopenState;

    @Column(length = WORKFLOW_REASON_MAX_LENGTH)
    private String reopenReason;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reopen_requested_by_id")
    private User reopenRequestedBy;

    private Instant reopenRequestedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reopen_reviewed_by_id")
    private User reopenReviewedBy;

    private Instant reopenReviewedAt;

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

    public boolean changeAssignedTechnician(User technician) {
        Long currentId = assignedTechnician == null ? null : assignedTechnician.getId();
        Long nextId = technician == null ? null : technician.getId();
        if (Objects.equals(currentId, nextId)) {
            return false;
        }
        assignedTechnician = technician;
        updatedAt = Instant.now();
        return true;
    }

    public boolean isEditable() { return status == TicketStatus.OPEN; }

    public boolean isCommunicationAllowed() {
        return status != TicketStatus.CLOSED;
    }

    public void recordCommentAt(Instant commentedAt) {
        updatedAt = commentedAt;
    }

    public boolean isEscalated() {
        return status == TicketStatus.ESCALATED;
    }

    public boolean isEscalationAllowed() {
        return status == TicketStatus.OPEN || status == TicketStatus.IN_PROGRESS;
    }

    public boolean isReopenRequestAllowed() {
        return status == TicketStatus.RESOLVED && !isReopenPending();
    }

    public boolean isReopenPending() {
        return reopenState == ReopenState.PENDING;
    }

    public void escalate(User actor, String reason) {
        Instant now = Instant.now();
        status = TicketStatus.ESCALATED;
        escalationReason = reason;
        escalatedBy = actor;
        escalatedAt = now;
        updatedAt = now;
    }

    public void requestReopening(User requester, String reason) {
        Instant now = Instant.now();
        reopenState = ReopenState.PENDING;
        reopenReason = reason;
        reopenRequestedBy = requester;
        reopenRequestedAt = now;
        reopenReviewedBy = null;
        reopenReviewedAt = null;
        updatedAt = now;
    }

    public void reviewReopening(User reviewer, boolean approved) {
        Instant now = Instant.now();
        reopenState = approved ? ReopenState.APPROVED : ReopenState.REJECTED;
        reopenReviewedBy = reviewer;
        reopenReviewedAt = now;
        if (approved) {
            status = TicketStatus.IN_PROGRESS;
            resolutionDescription = null;
            resolvedAt = null;
        }
        updatedAt = now;
    }

    public List<TicketStatus> allowedStatusTransitions(boolean administrator) {
        return switch (status) {
            case OPEN -> administrator
                    ? List.of(TicketStatus.IN_PROGRESS, TicketStatus.RESOLVED)
                    : List.of(TicketStatus.IN_PROGRESS);
            case IN_PROGRESS -> List.of(TicketStatus.RESOLVED);
            case ESCALATED -> administrator ? List.of(TicketStatus.IN_PROGRESS) : List.of();
            case RESOLVED -> administrator && !isReopenPending() ? List.of(TicketStatus.CLOSED) : List.of();
            case CLOSED -> List.of();
        };
    }

    public void changeStatus(TicketStatus next, String resolution, boolean administrator) {
        if (next == null || !allowedStatusTransitions(administrator).contains(next)) {
            throw new IllegalStateException("That status transition is unavailable");
        }
        String description = resolution == null ? "" : resolution.strip();
        if (next == TicketStatus.RESOLVED
                && (description.isEmpty() || description.length() > RESOLUTION_MAX_LENGTH)) {
            throw new IllegalArgumentException("Enter a resolution between 1 and 4,000 characters");
        }
        if (next != TicketStatus.RESOLVED && !description.isEmpty()) {
            throw new IllegalArgumentException("Enter a resolution only when resolving the ticket");
        }
        Instant now = Instant.now();
        if (next == TicketStatus.RESOLVED) {
            resolutionDescription = description;
            resolvedAt = now;
        }
        status = next;
        updatedAt = now;
    }
    public Long getId() { return id; }
    public Long getVersion() { return version; }
    public String getEscalationReason() { return escalationReason; }
    public User getEscalatedBy() { return escalatedBy; }
    public Instant getEscalatedAt() { return escalatedAt; }
    public ReopenState getReopenState() { return reopenState; }
    public String getReopenReason() { return reopenReason; }
    public User getReopenRequestedBy() { return reopenRequestedBy; }
    public Instant getReopenRequestedAt() { return reopenRequestedAt; }
    public User getReopenReviewedBy() { return reopenReviewedBy; }
    public Instant getReopenReviewedAt() { return reopenReviewedAt; }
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
    public String getResolutionDescription() { return resolutionDescription; }
    public Instant getResolvedAt() { return resolvedAt; }
    public User getAssignedTechnician() { return assignedTechnician; }
}
