package com.workdesk.controller;

import com.workdesk.dto.response.TicketStatusResponse;
import com.workdesk.service.LookupService;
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
public class TicketStatusController {

    private final LookupService lookupService;

    public TicketStatusController(LookupService lookupService) {
        this.lookupService = lookupService;
    }

    @GetMapping
    public ResponseEntity<List<TicketStatusResponse>> getAllTicketStatuses() {
        return ResponseEntity.ok(lookupService.getAllTicketStatuses());
    }
}
