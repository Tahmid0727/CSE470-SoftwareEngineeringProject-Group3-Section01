package com.isp.service;

import com.isp.entity.SupportTicket;
import com.isp.entity.TicketHistory.ActionType;
import com.isp.entity.TicketNotification;
import com.isp.entity.User;
import com.isp.repository.TicketNotificationRepository;
import com.isp.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

import static com.isp.entity.TicketHistory.ActionType.*;

@Service
@Transactional(readOnly = true)
public class TicketNotificationService {
    private static final List<String> MANAGING_ROLES = List.of("ADMIN", "ISP_EMPLOYEE");

    private final TicketNotificationRepository notifications;
    private final UserRepository users;

    public TicketNotificationService(TicketNotificationRepository notifications, UserRepository users) {
        this.notifications = notifications;
        this.users = users;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(SupportTicket ticket, User actor, ActionType action) {
        String message = switch (action) {
            case CREATED -> "A new support ticket was submitted.";
            case EDITED, CATEGORY_CHANGED -> "Ticket details were updated.";
            case PRIORITY_CHANGED -> "The ticket priority was updated.";
            case TECHNICIAN_ASSIGNED -> "A technician was assigned to the ticket.";
            case TECHNICIAN_UNASSIGNED -> "The technician assignment was removed.";
            case STATUS_CHANGED -> "The ticket status was updated.";
            case RESOLUTION_RECORDED -> "The ticket was resolved.";
            case COMMENT_ADDED -> "There is a new reply on the ticket.";
            case ESCALATED -> "The ticket was escalated.";
            case REOPENING_REQUESTED -> "A ticket reopening was requested.";
            case REOPENING_APPROVED -> "The ticket was reopened.";
            case REOPENING_REJECTED -> "The reopening request was declined.";
        };

        if (action != COMMENT_ADDED) {
            for (User staff : users.findAllByRoleInAndActiveTrue(MANAGING_ROLES)) {
                notifyRecipient(ticket, actor, staff, message);
            }
        }

        User customer = ticket.getCustomer();
        if (action != CREATED && action != PRIORITY_CHANGED && "CUSTOMER".equals(customer.getRole())) {
            notifyRecipient(ticket, actor, customer, message);
        }

        User technician = ticket.getAssignedTechnician();
        if (technician != null && "SUPPORT_TECHNICIAN".equals(technician.getRole())) {
            notifyRecipient(ticket, actor, technician, action == TECHNICIAN_ASSIGNED
                    ? "A ticket was assigned to you." : message);
        }
    }

    private void notifyRecipient(SupportTicket ticket, User actor, User recipient, String message) {
        if (recipient.isActive() && !recipient.getId().equals(actor.getId())) {
            notifications.save(new TicketNotification(recipient, ticket, message));
        }
    }

    List<Long> unreadTicketIds(User viewer, List<Long> ticketIds) {
        return notifications.findUnreadTicketIds(viewer.getId(), ticketIds);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void markTicketRead(User viewer, SupportTicket ticket) {
        // Only acknowledge updates included in the ticket snapshot the viewer opened.
        Long latestUnreadId = notifications.findLatestUnreadId(viewer.getId(), ticket.getId(), ticket.getUpdatedAt());
        if (latestUnreadId != null) {
            notifications.markTicketRead(viewer.getId(), ticket.getId(), latestUnreadId, Instant.now());
        }
    }
}
