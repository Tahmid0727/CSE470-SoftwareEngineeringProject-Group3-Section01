package com.isp.controller;

import com.isp.entity.SupportTicket;
import com.isp.entity.SupportTicket.TicketCategory;
import com.isp.entity.SupportTicket.TicketPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class TicketForm {
    @NotBlank
    @Size(max = SupportTicket.SUBJECT_MAX_LENGTH)
    private String subject;

    @NotBlank
    @Size(max = SupportTicket.DESCRIPTION_MAX_LENGTH)
    private String description;

    @NotNull(message = "Select a category.")
    private TicketCategory category;

    @NotNull(message = "Select a priority.")
    private TicketPriority priority;

    public TicketForm() {
    }

    public TicketForm(SupportTicket ticket) {
        subject = ticket.getSubject();
        description = ticket.getDescription();
        category = ticket.getCategory();
        priority = ticket.getPriority();
    }

    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public TicketCategory getCategory() { return category; }
    public void setCategory(TicketCategory category) { this.category = category; }
    public TicketPriority getPriority() { return priority; }
    public void setPriority(TicketPriority priority) { this.priority = priority; }
}
