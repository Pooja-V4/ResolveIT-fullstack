package com.workdesk.controller;

import com.workdesk.dto.request.AssignTicketRequest;
import com.workdesk.dto.request.UnassignTicketRequest;
import com.workdesk.dto.response.PagedResponse;
import com.workdesk.dto.response.TicketAssignmentHistoryResponse;
import com.workdesk.dto.response.TicketResponse;
import com.workdesk.service.TicketAssignmentService;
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
public class TicketAssignmentController {

    private final TicketAssignmentService ticketAssignmentService;

    public TicketAssignmentController(TicketAssignmentService ticketAssignmentService) {
        this.ticketAssignmentService = ticketAssignmentService;
    }

    @PatchMapping("/tickets/{id}/assign")
    public ResponseEntity<TicketResponse> assignTicket(
            @PathVariable @Positive(message = "Ticket ID must be positive") Long id,
            @Valid @RequestBody AssignTicketRequest request) {
        return ResponseEntity.ok(ticketAssignmentService.assignTicket(id, request));
    }

    @PatchMapping("/tickets/{id}/unassign")
    public ResponseEntity<TicketResponse> unassignTicket(
            @PathVariable @Positive(message = "Ticket ID must be positive") Long id,
            @Valid @RequestBody(required = false) UnassignTicketRequest request) {
        return ResponseEntity.ok(ticketAssignmentService.unassignTicket(id, request));
    }

    @GetMapping("/agents/tickets")
    public ResponseEntity<PagedResponse<TicketResponse>> getAgentTickets(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ticketAssignmentService.getAssignedTicketsForCurrentAgent(page, size));
    }

    @GetMapping("/tickets/{id}/assignment-history")
    public ResponseEntity<List<TicketAssignmentHistoryResponse>> getTicketAssignmentHistory(
            @PathVariable @Positive(message = "Ticket ID must be positive") Long id) {
        return ResponseEntity.ok(ticketAssignmentService.getTicketAssignmentHistory(id));
    }
}
