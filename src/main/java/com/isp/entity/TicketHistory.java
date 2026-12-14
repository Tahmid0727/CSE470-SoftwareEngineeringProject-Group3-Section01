package com.isp.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.Immutable;

import java.time.Instant;

@Entity
@Immutable
@Table(name = "ticket_history", indexes = @Index(
        name = "idx_ticket_history_ticket_created", columnList = "ticket_id, created_at, id"))
public class TicketHistory {
    public enum ActionType {
        CREATED, EDITED, CATEGORY_CHANGED, PRIORITY_CHANGED, TECHNICIAN_ASSIGNED,
        TECHNICIAN_UNASSIGNED, STATUS_CHANGED, RESOLUTION_RECORDED, COMMENT_ADDED,
        ESCALATED, REOPENING_REQUESTED, REOPENING_APPROVED, REOPENING_REJECTED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ticket_id", nullable = false)
    private SupportTicket ticket;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "actor_id", nullable = false)
    private User actor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ActionType actionType;

    @Column(nullable = false, length = SupportTicket.RESOLUTION_MAX_LENGTH)
    private String details;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected TicketHistory() {
    }

    public TicketHistory(SupportTicket ticket, User actor, ActionType actionType, String details) {
        this.ticket = ticket;
        this.actor = actor;
        this.actionType = actionType;
        this.details = details;
        this.createdAt = ticket.getUpdatedAt();
    }

    public Long getId() { return id; }
    public SupportTicket getTicket() { return ticket; }
    public User getActor() { return actor; }
    public ActionType getActionType() { return actionType; }
    public String getDetails() { return details; }
    public Instant getCreatedAt() { return createdAt; }
}
