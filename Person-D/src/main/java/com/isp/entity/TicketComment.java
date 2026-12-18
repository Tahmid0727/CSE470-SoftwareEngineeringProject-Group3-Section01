package com.isp.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "ticket_comments", indexes = @Index(
        name = "idx_ticket_comments_ticket_created", columnList = "ticket_id, created_at, id"))
public class TicketComment {
    public static final int TEXT_MAX_LENGTH = 2000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ticket_id", nullable = false)
    private SupportTicket ticket;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id", nullable = false)
    private User author;

    @Column(name = "comment_text", nullable = false, length = TEXT_MAX_LENGTH)
    private String text;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected TicketComment() {
    }

    public TicketComment(SupportTicket ticket, User author, String text) {
        this.ticket = ticket;
        this.author = author;
        this.text = text;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public User getAuthor() { return author; }
    public String getText() { return text; }
    public Instant getCreatedAt() { return createdAt; }
}
