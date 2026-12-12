package com.workdesk.controller;

import com.workdesk.dto.response.TicketStatusHistoryResponse;
import com.workdesk.service.TicketHistoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Positive;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST endpoints for retrieving ticket status audit trails under {@code /api/v1/tickets/{id}/history}.
 */
@RestController
@RequestMapping("/api/v1/tickets")
@Validated
@Tag(name = "Ticket History", description = "Immutable ticket status transition audit trails")
public class TicketHistoryController {

    private final TicketHistoryService ticketHistoryService;

    public TicketHistoryController(TicketHistoryService ticketHistoryService) {
        this.ticketHistoryService = ticketHistoryService;
    }

    @Operation(summary = "Get ticket status history", description = "Returns chronological status transitions for a ticket")
    @GetMapping("/{id}/history")
    public ResponseEntity<List<TicketStatusHistoryResponse>> getTicketHistory(
            @PathVariable @Positive(message = "Ticket ID must be positive") Long id) {
        return ResponseEntity.ok(ticketHistoryService.getTicketStatusHistory(id));
    }
}
