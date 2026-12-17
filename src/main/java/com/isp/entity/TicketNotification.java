package com.isp.entity;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "ticket_notifications", indexes = {
        @Index(name = "idx_ticket_notification_recent", columnList = "recipient_id, created_at, id"),
        @Index(name = "idx_ticket_notification_unread", columnList = "recipient_id, read_at")
})
public class TicketNotification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipient_id", nullable = false)
    private User recipient;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ticket_id", nullable = false)
    private SupportTicket ticket;

    @Column(nullable = false, length = 120)
    private String message;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "read_at")
    private Instant readAt;

    protected TicketNotification() {
    }

    public TicketNotification(User recipient, SupportTicket ticket, String message) {
        this.recipient = recipient;
        this.ticket = ticket;
        this.message = message;
        this.createdAt = ticket.getUpdatedAt();
    }
}
