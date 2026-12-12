package com.workdesk.controller;

import com.workdesk.dto.request.AssignTicketRequest;
import com.workdesk.dto.request.UnassignTicketRequest;
import com.workdesk.dto.response.PagedResponse;
import com.workdesk.dto.response.TicketAssignmentHistoryResponse;
import com.workdesk.dto.response.TicketResponse;
import com.workdesk.service.TicketAssignmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST endpoints for ticket assignment, unassignment, agent workload queue,
 * and assignment audit history under {@code /api/v1}.
 */
@RestController
@RequestMapping("/api/v1")
@Validated
@Tag(name = "Ticket Assignment", description = "Administrative ticket assignment, unassignment, agent queue, and assignment history")
public class TicketAssignmentController {

    private final TicketAssignmentService ticketAssignmentService;

    public TicketAssignmentController(TicketAssignmentService ticketAssignmentService) {
        this.ticketAssignmentService = ticketAssignmentService;
    }

    @Operation(summary = "Assign or reassign ticket", description = "Assigns a ticket to an active SUPPORT_AGENT and appends assignment history (ADMIN only)")
    @PatchMapping("/tickets/{id}/assign")
    public ResponseEntity<TicketResponse> assignTicket(
            @PathVariable @Positive(message = "Ticket ID must be positive") Long id,
            @Valid @RequestBody AssignTicketRequest request) {
        return ResponseEntity.ok(ticketAssignmentService.assignTicket(id, request));
    }

    @Operation(summary = "Unassign ticket", description = "Clears the assigned support agent and appends assignment history (ADMIN only)")
    @PatchMapping("/tickets/{id}/unassign")
    public ResponseEntity<TicketResponse> unassignTicket(
            @PathVariable @Positive(message = "Ticket ID must be positive") Long id,
            @Valid @RequestBody(required = false) UnassignTicketRequest request) {
        return ResponseEntity.ok(ticketAssignmentService.unassignTicket(id, request));
    }

    @Operation(summary = "Get current agent workload queue", description = "Returns paginated tickets assigned to the authenticated SUPPORT_AGENT or ADMIN")
    @GetMapping("/agents/tickets")
    public ResponseEntity<PagedResponse<TicketResponse>> getAgentTickets(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ticketAssignmentService.getAssignedTicketsForCurrentAgent(page, size));
    }

    @Operation(summary = "Get ticket assignment history", description = "Returns chronological assignment, reassignment, and unassignment events")
    @GetMapping("/tickets/{id}/assignment-history")
    public ResponseEntity<List<TicketAssignmentHistoryResponse>> getTicketAssignmentHistory(
            @PathVariable @Positive(message = "Ticket ID must be positive") Long id) {
        return ResponseEntity.ok(ticketAssignmentService.getTicketAssignmentHistory(id));
    }
}
