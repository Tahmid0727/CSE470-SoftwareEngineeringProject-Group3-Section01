package com.isp.service;

import com.isp.entity.SupportTicket.TicketCategory;
import com.isp.entity.SupportTicket.TicketPriority;
import com.isp.entity.SupportTicket.TicketStatus;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record TicketSearch(@Size(max = KEYWORD_MAX_LENGTH) String keyword, TicketStatus status,
                           TicketCategory category, TicketPriority priority, @Positive Long technicianId) {
    public static final int KEYWORD_MAX_LENGTH = 150;
}
