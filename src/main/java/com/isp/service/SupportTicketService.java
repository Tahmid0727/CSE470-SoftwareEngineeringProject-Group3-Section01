package com.isp.service;

import com.isp.entity.SupportTicket;
import com.isp.entity.SupportTicket.TicketCategory;
import com.isp.entity.SupportTicket.TicketPriority;
import com.isp.entity.SupportTicket.TicketStatus;
import com.isp.entity.TicketComment;
import com.isp.entity.TicketHistory;
import com.isp.entity.TicketHistory.ActionType;
import com.isp.entity.User;
import com.isp.repository.SupportTicketRepository;
import com.isp.repository.SupportTicketRepository.TechnicianWorkload;
import com.isp.repository.TicketCommentRepository;
import com.isp.repository.TicketHistoryRepository;
import com.isp.repository.UserRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import static com.isp.entity.TicketHistory.ActionType.*;

@Service
@Transactional(readOnly = true)
public class SupportTicketService {
    private static final String TECHNICIAN_ROLE = "SUPPORT_TECHNICIAN";
    private static final String ADMIN_REQUIRED = "An active administrator account is required";
    private final SupportTicketRepository tickets;
    private final UserRepository users;
    private final TicketCommentRepository comments;
    private final TicketHistoryRepository history;

    public SupportTicketService(SupportTicketRepository tickets, UserRepository users,
                                TicketCommentRepository comments, TicketHistoryRepository history) {
        this.tickets = tickets;
        this.users = users;
        this.comments = comments;
        this.history = history;
    }

    public List<SupportTicket> search(String email, TicketSearch filters) {
        User viewer = requireActiveUser(email);
        String scope = switch (viewer.getRole()) {
            case "CUSTOMER" -> "customer";
            case TECHNICIAN_ROLE -> "assignedTechnician";
            case "ADMIN", "ISP_EMPLOYEE" -> null;
            default -> throw new AccessDeniedException("This account cannot search tickets");
        };
        if (filters.priority() != null && "CUSTOMER".equals(viewer.getRole())) {
            throw new AccessDeniedException("Priority filtering is restricted to staff and technicians");
        }
        if (filters.technicianId() != null) {
            if (!"ADMIN".equals(viewer.getRole())) {
                throw new AccessDeniedException(ADMIN_REQUIRED);
            }
            users.findById(filters.technicianId()).filter(user -> TECHNICIAN_ROLE.equals(user.getRole()))
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select a support technician"));
        }
        String keyword = filters.keyword() == null ? "" : filters.keyword().strip();
        Long ticketId = searchTicketId(keyword);
        return tickets.findAll((ticket, query, builder) -> {
            List<Predicate> conditions = new ArrayList<>();
            if (scope != null) {
                conditions.add(builder.equal(ticket.get(scope).get("id"), viewer.getId()));
            }
            if (filters.status() != null) {
                conditions.add(builder.equal(ticket.get("status"), filters.status()));
            }
            if (filters.category() != null) {
                conditions.add(builder.equal(ticket.get("category"), filters.category()));
            }
            if (filters.priority() != null) {
                conditions.add(builder.isTrue(ticket.get("priorityConfirmed")));
                conditions.add(builder.equal(ticket.get("priority"), filters.priority()));
            }
            if (filters.technicianId() != null) {
                conditions.add(builder.equal(ticket.get("assignedTechnician").get("id"), filters.technicianId()));
            }
            if (ticketId != null && keyword.startsWith("#")) {
                conditions.add(builder.equal(ticket.get("id"), ticketId));
            } else if (!keyword.isEmpty()) {
                String pattern = "%" + keyword.toLowerCase(Locale.ROOT)
                        .replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
                Predicate textMatch = builder.or(
                        builder.like(builder.lower(ticket.get("subject")), pattern, '!'),
                        builder.like(builder.lower(ticket.get("description")), pattern, '!'));
                conditions.add(ticketId == null ? textMatch
                        : builder.or(textMatch, builder.equal(ticket.get("id"), ticketId)));
            }
            return builder.and(conditions.toArray(Predicate[]::new));
        }, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
    }

    private Long searchTicketId(String keyword) {
        if (keyword.matches("#?[0-9]{1,19}")) {
            try {
                return Long.valueOf(keyword.startsWith("#") ? keyword.substring(1) : keyword);
            } catch (NumberFormatException ignored) {
                // A number outside the ID range can still match ticket text.
            }
        }
        return null;
    }

    public List<User> searchTechnicians(String email) {
        requireAdministrator(email);
        return users.findAllByRoleOrderByFullNameAscIdAsc(TECHNICIAN_ROLE);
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
        User actor = customer(email);
        SupportTicket ticket = tickets.save(new SupportTicket(actor, subject, description, category));
        recordHistory(ticket, actor, CREATED, "Ticket created");
        return ticket;
    }

    @Transactional
    public void update(String email, Long id, String subject, String description,
                       TicketCategory category) {
        SupportTicket ticket = viewEditable(email, id);
        User actor = ticket.getCustomer();
        TicketCategory previousCategory = ticket.getCategory();
        boolean subjectChanged = !ticket.getSubject().equals(subject.strip());
        boolean descriptionChanged = !ticket.getDescription().equals(description.strip());
        ticket.updateDetails(subject, description, category);
        if (subjectChanged || descriptionChanged || previousCategory != category) {
            recordHistory(ticket, actor, EDITED, "Ticket details updated");
        }
        if (previousCategory != category) {
            recordHistory(ticket, actor, CATEGORY_CHANGED, changeDetails("Category", previousCategory, category));
        }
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
        TicketStatus previous = ticket.getStatus();
        ticket.escalate(actor, workflowReason(reason));
        recordStatusChange(ticket, actor, previous);
        recordHistory(ticket, actor, ESCALATED, ticket.getEscalationReason());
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
        recordHistory(ticket, requester, REOPENING_REQUESTED, ticket.getReopenReason());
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
        TicketStatus previous = ticket.getStatus();
        ticket.reviewReopening(reviewer, approve);
        recordHistory(ticket, reviewer, approve ? REOPENING_APPROVED : REOPENING_REJECTED,
                approve ? "Reopening approved" : "Reopening rejected");
        recordStatusChange(ticket, reviewer, previous);
    }

    private User workflowStaff(String email) {
        User user = requireActiveUser(email);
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
        User viewer = requireActiveUser(email);
        SupportTicket ticket = findTicket(id);
        verifyTicketAccess(viewer, ticket);
        List<TicketHistory> entries = switch (viewer.getRole()) {
            case "CUSTOMER" -> history.findAllByTicketIdAndActionTypeNotOrderByCreatedAtAscIdAsc(id, PRIORITY_CHANGED);
            case "ISP_EMPLOYEE" -> history.findAllByTicketIdAndActionTypeNotOrderByCreatedAtAscIdAsc(id, COMMENT_ADDED);
            default -> history.findAllByTicketIdOrderByCreatedAtAscIdAsc(id);
        };
        boolean canReadComments = !"ISP_EMPLOYEE".equals(viewer.getRole());
        return new TicketDetails(ticket, canReadComments ? comments.findAllByTicketIdOrderByCreatedAtAscIdAsc(id)
                : null, canReadComments && ticket.isCommunicationAllowed(), entries);
    }

    @Transactional
    public void addComment(String email, Long id, String text) {
        User author = requireActiveUser(email);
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
        recordHistory(ticket, author, COMMENT_ADDED, "Comment added");
    }

    public record TicketDetails(SupportTicket ticket, List<TicketComment> comments, boolean canComment,
                                List<TicketHistory> history) {}

    private Optional<User> findActiveUser(String email) {
        return users.findByEmail(email).filter(User::isActive);
    }

    private User requireActiveUser(String email) {
        return findActiveUser(email)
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
        User actor = requireStaff(email);
        SupportTicket ticket = findTicket(id);
        TicketPriority previous = ticket.getPriority();
        ticket.setStaffPriority(priority);
        if (previous != priority) {
            recordHistory(ticket, actor, PRIORITY_CHANGED,
                    changeDetails("Priority", previous == null ? "Pending review" : previous, priority));
        }
    }

    public List<User> assignableTechnicians(String email) {
        requireStaff(email);
        return users.findAllByRoleAndActiveTrueOrderByFullNameAscIdAsc(TECHNICIAN_ROLE);
    }

    @Transactional
    public void assignTechnician(String email, Long id, Long technicianId) {
        User actor = requireStaff(email);
        SupportTicket ticket = findTicket(id);
        User technician = users.findById(technicianId)
                .filter(user -> user.isActive() && TECHNICIAN_ROLE.equals(user.getRole()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Select an active support technician"));
        changeAssignment(ticket, actor, technician);
    }

    @Transactional
    public void removeTechnician(String email, Long id) {
        User actor = requireAdministrator(email);
        changeAssignment(findTicket(id), actor, null);
    }

    private void changeAssignment(SupportTicket ticket, User actor, User technician) {
        User previous = ticket.getAssignedTechnician();
        if (ticket.changeAssignedTechnician(technician)) {
            recordHistory(ticket, actor, technician == null ? TECHNICIAN_UNASSIGNED : TECHNICIAN_ASSIGNED,
                    changeDetails("Assigned technician", previous == null ? "Unassigned" : previous.getFullName(),
                            technician == null ? "Unassigned" : technician.getFullName()));
        }
    }

    public List<TechnicianWorkload> technicianWorkload(String email) {
        requireStaff(email);
        return tickets.findTechnicianWorkload(TECHNICIAN_ROLE,
                List.of(TicketStatus.OPEN, TicketStatus.IN_PROGRESS, TicketStatus.ESCALATED),
                List.of(TicketPriority.HIGH, TicketPriority.CRITICAL));
    }

    @Transactional
    public void updateStatusAsTechnician(String email, Long id, TicketStatus status, String resolution) {
        User actor = technician(email);
        SupportTicket ticket = findTicket(id);
        verifyTicketAccess(actor, ticket);
        changeStatus(ticket, actor, status, resolution);
    }

    @Transactional
    public void updateStatusAsStaff(String email, Long id, TicketStatus status, String resolution) {
        User staff = requireStaff(email);
        changeStatus(findTicket(id), staff, status, resolution);
    }

    private void changeStatus(SupportTicket ticket, User actor, TicketStatus status, String resolution) {
        TicketStatus previous = ticket.getStatus();
        try {
            ticket.changeStatus(status, resolution, "ADMIN".equals(actor.getRole()));
        } catch (IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage(), exception);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        }
        recordStatusChange(ticket, actor, previous);
        if (status == TicketStatus.RESOLVED) {
            recordHistory(ticket, actor, RESOLUTION_RECORDED, ticket.getResolutionDescription());
        }
    }

    private void recordStatusChange(SupportTicket ticket, User actor, TicketStatus previous) {
        if (previous != ticket.getStatus()) {
            recordHistory(ticket, actor, STATUS_CHANGED, changeDetails("Status", previous, ticket.getStatus()));
        }
    }

    private String changeDetails(String field, Object previous, Object current) {
        return field + " changed from " + previous + " to " + current;
    }

    private void recordHistory(SupportTicket ticket, User actor, ActionType action, String details) {
        history.save(new TicketHistory(ticket, actor, action, details));
    }

    private User requireAdministrator(String email) {
        return findActiveUser(email)
                .filter(user -> "ADMIN".equals(user.getRole()))
                .orElseThrow(() -> new AccessDeniedException(ADMIN_REQUIRED));
    }

    private User technician(String email) {
        return findActiveUser(email)
                .filter(user -> TECHNICIAN_ROLE.equals(user.getRole()))
                .orElseThrow(() -> new AccessDeniedException("An active support technician account is required"));
    }

    private User requireStaff(String email) {
        return findActiveUser(email)
                .filter(user -> "ADMIN".equals(user.getRole()) || "ISP_EMPLOYEE".equals(user.getRole()))
                .orElseThrow(() -> new AccessDeniedException("An active administrator or ISP employee account is required"));
    }

    private User customer(String email) {
        return findActiveUser(email)
                .filter(user -> "CUSTOMER".equals(user.getRole()))
                .orElseThrow(() -> new AccessDeniedException("An active customer account is required"));
    }
}
