package com.isp.service;

import com.isp.entity.SupportTicket;
import com.isp.entity.SupportTicket.TicketCategory;
import com.isp.entity.SupportTicket.TicketPriority;
import com.isp.entity.SupportTicket.TicketStatus;
import com.isp.entity.User;
import com.isp.repository.SupportTicketRepository;
import com.isp.repository.SupportTicketRepository.TechnicianWorkload;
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

    public SupportTicketService(SupportTicketRepository tickets, UserRepository users) {
        this.tickets = tickets;
        this.users = users;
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

    public SupportTicket viewForStaff(String email, Long id) {
        requireStaff(email);
        return findTicket(id);
    }

    private SupportTicket findTicket(Long id) {
        return tickets.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found"));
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
        requireAdministrator(email);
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
    public void updateStatusAsAdministrator(String email, Long id, TicketStatus status, String resolution) {
        requireAdministrator(email);
        changeStatus(findTicket(id), status, resolution, true);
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

    private void requireStaff(String email) {
        users.findByEmail(email)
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
