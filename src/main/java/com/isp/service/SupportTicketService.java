package com.isp.service;

import com.isp.entity.SupportTicket;
import com.isp.entity.SupportTicket.TicketCategory;
import com.isp.entity.SupportTicket.TicketPriority;
import com.isp.entity.SupportTicket.TicketStatus;
import com.isp.entity.TicketComment;
import com.isp.entity.User;
import com.isp.repository.SupportTicketRepository;
import com.isp.repository.SupportTicketRepository.TechnicianWorkload;
import com.isp.repository.TicketCommentRepository;
import com.isp.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class SupportTicketService {
    private static final String TECHNICIAN_ROLE = "SUPPORT_TECHNICIAN";
    private final SupportTicketRepository tickets;
    private final UserRepository users;
    private final TicketCommentRepository comments;

    public SupportTicketService(SupportTicketRepository tickets, UserRepository users,
                                TicketCommentRepository comments) {
        this.tickets = tickets;
        this.users = users;
        this.comments = comments;
    }

    public List<SupportTicket> list(String email) {
        return tickets.findAllByCustomerIdOrderByCreatedAtDescIdDesc(customer(email).getId());
    }

    public SupportTicket view(String email, Long id) {
        return tickets.findByIdAndCustomerId(id, customer(email).getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found"));
    }

    public SupportTicket viewEditable(String email, Long id) {
        SupportTicket ticket = view(email, id);
        if (!ticket.isEditable()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only open tickets can be edited");
        }
        return ticket;
    }

    @Transactional
    public SupportTicket create(String email, String subject, String description,
                                TicketCategory category) {
        return tickets.save(new SupportTicket(customer(email), subject, description, category));
    }

    @Transactional
    public void update(String email, Long id, String subject, String description,
                       TicketCategory category) {
        viewEditable(email, id).updateDetails(subject, description, category);
    }

    public List<SupportTicket> listForStaff(String email) {
        requireStaff(email);
        return tickets.findAllByOrderByCreatedAtDescIdDesc();
    }

    public List<SupportTicket> listEscalated(String email) {
        requireAdministrator(email);
        return tickets.findAllByStatusOrderByCreatedAtDescIdDesc(TicketStatus.ESCALATED);
    }

    @Transactional
    public void escalate(String email, Long id, String reason) {
        User actor = workflowStaff(email);
        SupportTicket ticket = findTicket(id);
        verifyTicketAccess(actor, ticket);
        if (!ticket.isEscalationAllowed()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only open or in-progress tickets can be escalated");
        }
        ticket.escalate(actor, workflowReason(reason));
    }

    @Transactional
    public void requestReopening(String email, Long id, String reason) {
        User requester = customer(email);
        SupportTicket ticket = findTicket(id);
        verifyTicketAccess(requester, ticket);
        if (!ticket.isReopenRequestAllowed()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Only resolved tickets without a pending request can be submitted for reopening");
        }
        ticket.requestReopening(requester, workflowReason(reason));
    }

    @Transactional
    public void reviewReopening(String email, Long id, Long version, boolean approve) {
        User reviewer = workflowStaff(email);
        SupportTicket ticket = findTicket(id);
        verifyTicketAccess(reviewer, ticket);
        if (ticket.getStatus() != TicketStatus.RESOLVED || !ticket.isReopenPending()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "There is no pending reopening request");
        }
        if (!ticket.getVersion().equals(version)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ticket changed. Reload and try again");
        }
        ticket.reviewReopening(reviewer, approve);
    }

    private User workflowStaff(String email) {
        User user = activeCommentUser(email);
        if (!"ADMIN".equals(user.getRole()) && !TECHNICIAN_ROLE.equals(user.getRole())) {
            throw new AccessDeniedException("An active administrator or support technician account is required");
        }
        return user;
    }

    private String workflowReason(String reason) {
        String text = reason == null ? "" : reason.strip();
        if (text.isEmpty() || text.length() > SupportTicket.WORKFLOW_REASON_MAX_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a reason between 1 and 2,000 characters");
        }
        return text;
    }

    public SupportTicket viewForStaff(String email, Long id) {
        requireStaff(email);
        return findTicket(id);
    }

    private SupportTicket findTicket(Long id) {
        return tickets.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found"));
    }

    public TicketDetails details(String email, Long id) {
        User viewer = activeCommentUser(email);
        SupportTicket ticket = findTicket(id);
        verifyTicketAccess(viewer, ticket);
        if ("ISP_EMPLOYEE".equals(viewer.getRole())) {
            return new TicketDetails(ticket, null, false);
        }
        return new TicketDetails(ticket, comments.findAllByTicketIdOrderByCreatedAtAscIdAsc(id),
                ticket.isCommunicationAllowed());
    }

    @Transactional
    public void addComment(String email, Long id, String text) {
        User author = activeCommentUser(email);
        if ("ISP_EMPLOYEE".equals(author.getRole())) {
            throw new AccessDeniedException("This account cannot add ticket comments");
        }
        // Keep assignment and status stable until the comment transaction finishes.
        SupportTicket ticket = tickets.findByIdForComment(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found"));
        verifyTicketAccess(author, ticket);
        if (!ticket.isCommunicationAllowed()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Comments are closed for this ticket");
        }
        String normalized = text == null ? "" : text.strip();
        if (normalized.isEmpty() || normalized.length() > TicketComment.TEXT_MAX_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a comment between 1 and 2,000 characters");
        }
        TicketComment comment = comments.save(new TicketComment(ticket, author, normalized));
        ticket.recordCommentAt(comment.getCreatedAt());
    }

    public record TicketDetails(SupportTicket ticket, List<TicketComment> comments, boolean canComment) {}

    private User activeCommentUser(String email) {
        return users.findByEmail(email).filter(User::isActive)
                .orElseThrow(() -> new AccessDeniedException("An active account is required"));
    }

    private void verifyTicketAccess(User viewer, SupportTicket ticket) {
        boolean allowed = switch (viewer.getRole()) {
            case "ADMIN", "ISP_EMPLOYEE" -> true;
            case "CUSTOMER" -> viewer.getId().equals(ticket.getCustomer().getId());
            case TECHNICIAN_ROLE -> ticket.getAssignedTechnician() != null
                    && viewer.getId().equals(ticket.getAssignedTechnician().getId());
            default -> throw new AccessDeniedException("This account cannot access tickets");
        };
        if (!allowed) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found");
        }
    }

    @Transactional
    public void setPriority(String email, Long id, TicketPriority priority) {
        viewForStaff(email, id).setStaffPriority(priority);
    }

    public List<User> assignableTechnicians(String email) {
        requireStaff(email);
        return users.findAllByRoleAndActiveTrueOrderByFullNameAscIdAsc(TECHNICIAN_ROLE);
    }

    @Transactional
    public void assignTechnician(String email, Long id, Long technicianId) {
        requireStaff(email);
        SupportTicket ticket = findTicket(id);
        User technician = users.findById(technicianId)
                .filter(user -> user.isActive() && TECHNICIAN_ROLE.equals(user.getRole()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Select an active support technician"));
        ticket.setAssignedTechnician(technician);
    }

    @Transactional
    public void removeTechnician(String email, Long id) {
        requireAdministrator(email);
        findTicket(id).setAssignedTechnician(null);
    }

    public List<TechnicianWorkload> technicianWorkload(String email) {
        requireStaff(email);
        return tickets.findTechnicianWorkload(TECHNICIAN_ROLE,
                List.of(TicketStatus.OPEN, TicketStatus.IN_PROGRESS, TicketStatus.ESCALATED),
                List.of(TicketPriority.HIGH, TicketPriority.CRITICAL));
    }

    public List<SupportTicket> listForTechnician(String email) {
        return tickets.findAllByAssignedTechnicianIdOrderByCreatedAtDescIdDesc(technician(email).getId());
    }

    public SupportTicket viewForTechnician(String email, Long id) {
        return tickets.findByIdAndAssignedTechnicianId(id, technician(email).getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found"));
    }

    @Transactional
    public void updateStatusAsTechnician(String email, Long id, TicketStatus status, String resolution) {
        changeStatus(viewForTechnician(email, id), status, resolution, false);
    }

    @Transactional
    public void updateStatusAsStaff(String email, Long id, TicketStatus status, String resolution) {
        User staff = requireStaff(email);
        changeStatus(findTicket(id), status, resolution, "ADMIN".equals(staff.getRole()));
    }

    private void changeStatus(SupportTicket ticket, TicketStatus status, String resolution, boolean administrator) {
        try {
            ticket.changeStatus(status, resolution, administrator);
        } catch (IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage(), exception);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        }
    }

    private void requireAdministrator(String email) {
        users.findByEmail(email)
                .filter(user -> user.isActive() && "ADMIN".equals(user.getRole()))
                .orElseThrow(() -> new AccessDeniedException("An active administrator account is required"));
    }

    private User technician(String email) {
        return users.findByEmail(email)
                .filter(user -> user.isActive() && TECHNICIAN_ROLE.equals(user.getRole()))
                .orElseThrow(() -> new AccessDeniedException("An active support technician account is required"));
    }

    private User requireStaff(String email) {
        return users.findByEmail(email)
                .filter(user -> user.isActive() &&
                        ("ADMIN".equals(user.getRole()) || "ISP_EMPLOYEE".equals(user.getRole())))
                .orElseThrow(() -> new AccessDeniedException("An active administrator or ISP employee account is required"));
    }

    private User customer(String email) {
        return users.findByEmail(email)
                .filter(user -> user.isActive() && "CUSTOMER".equals(user.getRole()))
                .orElseThrow(() -> new AccessDeniedException("An active customer account is required"));
    }
}
