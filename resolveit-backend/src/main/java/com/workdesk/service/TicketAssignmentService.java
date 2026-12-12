package com.workdesk.service;

import com.workdesk.dto.request.AssignTicketRequest;
import com.workdesk.dto.request.UnassignTicketRequest;
import com.workdesk.dto.response.PagedResponse;
import com.workdesk.dto.response.TicketAssignmentHistoryResponse;
import com.workdesk.dto.response.TicketResponse;

import java.util.List;

/**
 * Service contract for ticket assignment, unassignment, agent workload retrieval,
 * and assignment audit history.
 */
public interface TicketAssignmentService {

    TicketResponse assignTicket(Long ticketId, AssignTicketRequest request);

    TicketResponse unassignTicket(Long ticketId, UnassignTicketRequest request);

    PagedResponse<TicketResponse> getAssignedTicketsForCurrentAgent(int page, int size);

    List<TicketAssignmentHistoryResponse> getTicketAssignmentHistory(Long ticketId);
}
