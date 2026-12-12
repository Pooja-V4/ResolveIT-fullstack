package com.workdesk.service;

import com.workdesk.dto.request.CreateTicketRequest;
import com.workdesk.dto.request.TicketFilterCriteria;
import com.workdesk.dto.request.UpdateTicketRequest;
import com.workdesk.dto.request.UpdateTicketStatusRequest;
import com.workdesk.dto.response.PagedResponse;
import com.workdesk.dto.response.TicketResponse;

/**
 * Core service contract for creating, searching/filtering, retrieving,
 * updating, deleting, and transitioning support tickets.
 */
public interface TicketService {

    TicketResponse createTicket(CreateTicketRequest request);

    TicketResponse getTicketById(Long ticketId);

    PagedResponse<TicketResponse> getTickets(int page, int size);

    PagedResponse<TicketResponse> getTickets(TicketFilterCriteria criteria);

    TicketResponse updateTicket(Long ticketId, UpdateTicketRequest request);

    void deleteTicket(Long ticketId);

    TicketResponse updateTicketStatus(Long ticketId, UpdateTicketStatusRequest request);
}
