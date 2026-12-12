package com.workdesk.controller;

import com.workdesk.dto.response.PriorityResponse;
import com.workdesk.service.LookupService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST endpoint exposing PostgreSQL-backed ticket priorities under {@code /api/v1/priorities}.
 */
@RestController
@RequestMapping("/api/v1/priorities")
public class PriorityController {

    private final LookupService lookupService;

    public PriorityController(LookupService lookupService) {
        this.lookupService = lookupService;
    }

    @GetMapping
    public ResponseEntity<List<PriorityResponse>> getAllPriorities() {
        return ResponseEntity.ok(lookupService.getAllPriorities());
    }
}
