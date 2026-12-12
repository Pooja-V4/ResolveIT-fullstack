package com.workdesk.controller;

import com.workdesk.dto.response.TicketStatusResponse;
import com.workdesk.service.LookupService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST endpoint exposing PostgreSQL-backed ticket statuses under {@code /api/v1/ticket-statuses}.
 */
@RestController
@RequestMapping("/api/v1/ticket-statuses")
@Tag(name = "Ticket Statuses", description = "PostgreSQL-backed ticket workflow status lookup")
public class TicketStatusController {

    private final LookupService lookupService;

    public TicketStatusController(LookupService lookupService) {
        this.lookupService = lookupService;
    }

    @Operation(summary = "List ticket statuses")
    @GetMapping
    public ResponseEntity<List<TicketStatusResponse>> getAllTicketStatuses() {
        return ResponseEntity.ok(lookupService.getAllTicketStatuses());
    }
}
