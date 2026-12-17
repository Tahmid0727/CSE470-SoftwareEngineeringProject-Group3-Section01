package com.isp.controller;

import com.isp.entity.SupportTicket;
import com.isp.entity.SupportTicket.TicketCategory;
import com.isp.entity.SupportTicket.TicketPriority;
import com.isp.entity.SupportTicket.TicketStatus;
import com.isp.entity.TicketComment;
import com.isp.repository.SupportTicketRepository.TechnicianWorkload;
import com.isp.service.SupportTicketService;
import com.isp.service.SupportTicketService.TicketDetails;
import com.isp.service.SupportTicketService.TicketListOrder;
import com.isp.service.TicketSearch;
import jakarta.validation.Valid;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.security.Principal;

@Controller
@RequestMapping("/tickets")
public class SupportTicketController {
    private final SupportTicketService tickets;

    public SupportTicketController(SupportTicketService tickets) {
        this.tickets = tickets;
    }

    @InitBinder("ticketForm")
    public void bindTicketFields(WebDataBinder binder) {
        binder.setAllowedFields("subject", "description", "category");
    }

    @ModelAttribute("categories")
    public TicketCategory[] categories() {
        return TicketCategory.values();
    }

    @GetMapping
    public String list(Principal principal, @Valid @ModelAttribute("filters") TicketSearch filters,
                       @RequestParam(defaultValue = "LATEST_ACTIVITY") TicketListOrder order,
                       Model model) {
        return searchList(principal, filters, order, model);
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("ticketForm", new TicketForm());
        return "tickets/form";
    }

    @PostMapping
    public String create(Principal principal, @Valid @ModelAttribute("ticketForm") TicketForm form,
                         BindingResult errors) {
        if (errors.hasErrors()) {
            return "tickets/form";
        }
        SupportTicket ticket = tickets.create(principal.getName(), form.getSubject(),
                form.getDescription(), form.getCategory());
        return "redirect:/tickets/" + ticket.getId();
    }

    @GetMapping("/{id}")
    public String details(Principal principal, @PathVariable Long id, Model model) {
        addTicketDetails(principal, id, model);
        return "tickets/details";
    }

    @GetMapping("/{id}/edit")
    public String editForm(Principal principal, @PathVariable Long id, Model model) {
        model.addAttribute("ticketForm", new TicketForm(tickets.viewEditable(principal.getName(), id)));
        model.addAttribute("ticketId", id);
        return "tickets/form";
    }

    @PostMapping("/{id}/edit")
    public String edit(Principal principal, @PathVariable Long id,
                       @Valid @ModelAttribute("ticketForm") TicketForm form,
                       BindingResult errors, Model model) {
        if (errors.hasErrors()) {
            tickets.viewEditable(principal.getName(), id);
            model.addAttribute("ticketId", id);
            return "tickets/form";
        }
        tickets.update(principal.getName(), id, form.getSubject(), form.getDescription(),
                form.getCategory());
        return "redirect:/tickets/" + id;
    }

    @GetMapping("/manage")
    public String managementList(Authentication principal, @Valid @ModelAttribute("filters") TicketSearch filters,
                                 @RequestParam(defaultValue = "LATEST_ACTIVITY") TicketListOrder order,
                                 Model model) {
        model.addAttribute("staffView", true);
        boolean administrator = isAdministrator(principal);
        model.addAttribute("assignmentAdmin", administrator);
        if (administrator) {
            model.addAttribute("filterTechnicians", tickets.searchTechnicians(principal.getName()));
        }
        model.addAttribute("filterPriorities", TicketPriority.values());
        return searchList(principal, filters, order, model);
    }

    @GetMapping("/manage/{id}")
    public String managementDetails(Authentication principal, @PathVariable Long id, Model model) {
        SupportTicket ticket = addTicketDetails(principal, id, model);
        boolean administrator = isAdministrator(principal);
        model.addAttribute("staffView", true);
        model.addAttribute("priorities", TicketPriority.values());
        model.addAttribute("technicians", tickets.assignableTechnicians(principal.getName()));
        model.addAttribute("assignmentAdmin", administrator);
        model.addAttribute("statusOptions", ticket.allowedStatusTransitions(administrator));
        return "tickets/details";
    }

    @GetMapping("/manage/escalated")
    public String escalatedTickets(Principal principal,
                                   @RequestParam(defaultValue = "LATEST_ACTIVITY") TicketListOrder order, Model model) {
        model.addAttribute("tickets", tickets.listEscalated(principal.getName(), order));
        model.addAttribute("ticketOrder", order);
        model.addAttribute("staffView", true);
        model.addAttribute("escalatedView", true);
        return "tickets/list";
    }

    @PostMapping("/manage/{id}/escalation")
    public String escalateManagedTicket(Principal principal, @PathVariable Long id, @RequestParam String reason) {
        tickets.escalate(principal.getName(), id, reason);
        return "redirect:/tickets/manage/" + id;
    }

    @PostMapping("/assigned/{id}/escalation")
    public String escalateAssignedTicket(Principal principal, @PathVariable Long id, @RequestParam String reason) {
        tickets.escalate(principal.getName(), id, reason);
        return "redirect:/tickets/assigned/" + id;
    }

    @PostMapping("/{id}/reopening")
    public String requestReopening(Principal principal, @PathVariable Long id, @RequestParam String reason) {
        tickets.requestReopening(principal.getName(), id, reason);
        return "redirect:/tickets/" + id;
    }

    @PostMapping("/manage/{id}/reopening/review")
    public String reviewManagedReopening(Principal principal, @PathVariable Long id,
                                         @RequestParam Long version, @RequestParam boolean approve) {
        tickets.reviewReopening(principal.getName(), id, version, approve);
        return "redirect:/tickets/manage/" + id;
    }

    @PostMapping("/assigned/{id}/reopening/review")
    public String reviewAssignedReopening(Principal principal, @PathVariable Long id,
                                          @RequestParam Long version, @RequestParam boolean approve) {
        tickets.reviewReopening(principal.getName(), id, version, approve);
        return "redirect:/tickets/assigned/" + id;
    }

    @PostMapping("/manage/{id}/priority")
    public String setPriority(Principal principal, @PathVariable Long id,
                              @RequestParam TicketPriority priority) {
        tickets.setPriority(principal.getName(), id, priority);
        return "redirect:/tickets/manage/" + id;
    }

    @PostMapping("/manage/{id}/assignment")
    public String assignTechnician(Principal principal, @PathVariable Long id,
                                   @RequestParam Long technicianId) {
        tickets.assignTechnician(principal.getName(), id, technicianId);
        return "redirect:/tickets/manage/" + id;
    }

    @PostMapping("/manage/{id}/assignment/remove")
    public String removeTechnician(Principal principal, @PathVariable Long id) {
        tickets.removeTechnician(principal.getName(), id);
        return "redirect:/tickets/manage/" + id;
    }

    @PostMapping("/manage/{id}/assignment/automatic")
    public String assignAutomatically(Principal principal, @PathVariable Long id,
                                      @RequestParam Long version, @RequestParam(defaultValue = "false") boolean reassign,
                                      RedirectAttributes redirect) {
        var result = tickets.assignAutomatically(principal.getName(), id, version, reassign);
        if (result.technicianId() != null) {
            redirect.addFlashAttribute("automaticTechnicianId", result.technicianId());
        } else {
            redirect.addFlashAttribute("automaticAssignmentProblem", result.problem());
        }
        return "redirect:/tickets/manage/" + id;
    }

    @GetMapping("/manage/workload")
    public String workload(Principal principal, Model model) {
        var workload = tickets.technicianWorkload(principal.getName());
        long maxActiveCount = workload.stream().mapToLong(TechnicianWorkload::getActiveCount).max().orElse(0);
        model.addAttribute("workload", workload);
        model.addAttribute("workloadScale", Math.max(1, maxActiveCount));
        return "tickets/workload";
    }

    @GetMapping("/assigned")
    public String assignedList(Principal principal, @Valid @ModelAttribute("filters") TicketSearch filters,
                               @RequestParam(defaultValue = "LATEST_ACTIVITY") TicketListOrder order,
                               Model model) {
        model.addAttribute("technicianView", true);
        model.addAttribute("filterPriorities", TicketPriority.values());
        return searchList(principal, filters, order, model);
    }

    private String searchList(Principal principal, TicketSearch filters, TicketListOrder order, Model model) {
        model.addAttribute("tickets", tickets.search(principal.getName(), filters, order));
        model.addAttribute("ticketOrder", order);
        model.addAttribute("filterStatuses", TicketStatus.values());
        model.addAttribute("keywordMaxLength", TicketSearch.KEYWORD_MAX_LENGTH);
        return "tickets/list";
    }

    @GetMapping("/assigned/{id}")
    public String assignedDetails(Principal principal, @PathVariable Long id, Model model) {
        SupportTicket ticket = addTicketDetails(principal, id, model);
        model.addAttribute("technicianView", true);
        model.addAttribute("statusOptions", ticket.allowedStatusTransitions(false));
        return "tickets/details";
    }

    @PostMapping("/manage/{id}/status")
    public String updateManagedStatus(Principal principal, @PathVariable Long id,
                                      @RequestParam TicketStatus status,
                                      @RequestParam(required = false) String resolution) {
        tickets.updateStatusAsStaff(principal.getName(), id, status, resolution);
        return "redirect:/tickets/manage/" + id;
    }

    @PostMapping("/{id}/comments")
    public String addCustomerComment(Principal principal, @PathVariable Long id, @RequestParam String text) {
        tickets.addComment(principal.getName(), id, text);
        return "redirect:/tickets/" + id + "#comments";
    }

    @PostMapping("/assigned/{id}/comments")
    public String addTechnicianComment(Principal principal, @PathVariable Long id, @RequestParam String text) {
        tickets.addComment(principal.getName(), id, text);
        return "redirect:/tickets/assigned/" + id + "#comments";
    }

    @PostMapping("/manage/{id}/comments")
    public String addAdministratorComment(Principal principal, @PathVariable Long id, @RequestParam String text) {
        tickets.addComment(principal.getName(), id, text);
        return "redirect:/tickets/manage/" + id + "#comments";
    }

    private SupportTicket addTicketDetails(Principal principal, Long id, Model model) {
        TicketDetails details = tickets.details(principal.getName(), id);
        model.addAttribute("ticket", details.ticket());
        model.addAttribute("comments", details.comments());
        model.addAttribute("history", details.history());
        model.addAttribute("updatedAt", details.updatedAt());
        model.addAttribute("canComment", details.canComment());
        model.addAttribute("commentMaxLength", TicketComment.TEXT_MAX_LENGTH);
        model.addAttribute("workflowReasonMaxLength", SupportTicket.WORKFLOW_REASON_MAX_LENGTH);
        return details.ticket();
    }

    @PostMapping("/assigned/{id}/status")
    public String updateAssignedStatus(Principal principal, @PathVariable Long id,
                                       @RequestParam TicketStatus status,
                                       @RequestParam(required = false) String resolution) {
        tickets.updateStatusAsTechnician(principal.getName(), id, status, resolution);
        return "redirect:/tickets/assigned/" + id;
    }

    @ModelAttribute("resolutionMaxLength")
    public int resolutionMaxLength() {
        return SupportTicket.RESOLUTION_MAX_LENGTH;
    }

    private boolean isAdministrator(Authentication principal) {
        return principal.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<String> ticketChanged() {
        return ResponseEntity.status(HttpStatus.CONFLICT).body("Ticket changed. Reload and try again.");
    }
}
