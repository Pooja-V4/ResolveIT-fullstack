package com.workdesk.service;

import com.workdesk.dto.response.TicketStatusHistoryResponse;

import java.util.List;

/**
 * Service contract for retrieving immutable ticket status history trails.
 */
public interface TicketHistoryService {

    List<TicketStatusHistoryResponse> getTicketStatusHistory(Long ticketId);
}
