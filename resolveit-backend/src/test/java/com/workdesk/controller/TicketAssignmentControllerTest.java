package com.workdesk.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.workdesk.config.SecurityConfig;
import com.workdesk.dto.request.AssignTicketRequest;
import com.workdesk.dto.request.UnassignTicketRequest;
import com.workdesk.dto.response.CategoryResponse;
import com.workdesk.dto.response.EmployeeSummaryResponse;
import com.workdesk.dto.response.PagedResponse;
import com.workdesk.dto.response.PriorityResponse;
import com.workdesk.dto.response.TicketAssignmentHistoryResponse;
import com.workdesk.dto.response.TicketResponse;
import com.workdesk.dto.response.TicketStatusResponse;
import com.workdesk.enums.Role;
import com.workdesk.security.JwtAuthenticationFilter;
import com.workdesk.service.TicketAssignmentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        value = TicketAssignmentController.class,
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = {SecurityConfig.class, JwtAuthenticationFilter.class}
        )
)
@AutoConfigureMockMvc(addFilters = false)
class TicketAssignmentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TicketAssignmentService ticketAssignmentService;

    @Test
    void assignTicket_shouldReturnAssignedTicket() throws Exception {
        AssignTicketRequest request = new AssignTicketRequest(20L, "Assigning to Priya");
        EmployeeSummaryResponse agent = new EmployeeSummaryResponse(20L, "Priya Nair", "priya@workdesk.com", Role.SUPPORT_AGENT);

        when(ticketAssignmentService.assignTicket(eq(101L), any(AssignTicketRequest.class)))
                .thenReturn(sampleTicketResponse(101L, agent));

        mockMvc.perform(patch("/api/v1/tickets/101/assign")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticketId").value(101))
                .andExpect(jsonPath("$.assignedTo.employeeId").value(20))
                .andExpect(jsonPath("$.assignedTo.name").value("Priya Nair"));
    }

    @Test
    void assignTicket_shouldReturnBadRequestWhenAgentIdInvalid() throws Exception {
        AssignTicketRequest invalid = new AssignTicketRequest(-5L, "Invalid");

        mockMvc.perform(patch("/api/v1/tickets/101/assign")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());

        verify(ticketAssignmentService, never()).assignTicket(any(), any());
    }

    @Test
    void unassignTicket_shouldSupportOptionalRequestBody() throws Exception {
        when(ticketAssignmentService.unassignTicket(eq(101L), any()))
                .thenReturn(sampleTicketResponse(101L, null));

        mockMvc.perform(patch("/api/v1/tickets/101/unassign"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticketId").value(101))
                .andExpect(jsonPath("$.assignedTo").isEmpty());

        mockMvc.perform(patch("/api/v1/tickets/101/unassign")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UnassignTicketRequest("Rebalancing"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignedTo").isEmpty());
    }

    @Test
    void getAgentTickets_shouldReturnPagedQueue() throws Exception {
        EmployeeSummaryResponse agent = new EmployeeSummaryResponse(20L, "Priya Nair", "priya@workdesk.com", Role.SUPPORT_AGENT);
        PagedResponse<TicketResponse> paged = new PagedResponse<>(
                List.of(sampleTicketResponse(101L, agent)),
                0,
                10,
                1L,
                1,
                true
        );
        when(ticketAssignmentService.getAssignedTicketsForCurrentAgent(0, 10)).thenReturn(paged);

        mockMvc.perform(get("/api/v1/agents/tickets")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].ticketId").value(101))
                .andExpect(jsonPath("$.content[0].assignedTo.employeeId").value(20));
    }

    @Test
    void getTicketAssignmentHistory_shouldReturnHistoryEntries() throws Exception {
        EmployeeSummaryResponse agent = new EmployeeSummaryResponse(20L, "Priya Nair", "priya@workdesk.com", Role.SUPPORT_AGENT);
        EmployeeSummaryResponse admin = new EmployeeSummaryResponse(1L, "Aarav Sharma", "aarav@workdesk.com", Role.ADMIN);

        TicketAssignmentHistoryResponse entry = new TicketAssignmentHistoryResponse(
                1L,
                101L,
                null,
                agent,
                admin,
                LocalDateTime.of(2026, 12, 12, 16, 10),
                "Assigned to Priya Nair"
        );
        when(ticketAssignmentService.getTicketAssignmentHistory(101L)).thenReturn(List.of(entry));

        mockMvc.perform(get("/api/v1/tickets/101/assignment-history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].assignmentHistoryId").value(1))
                .andExpect(jsonPath("$[0].ticketId").value(101))
                .andExpect(jsonPath("$[0].newAgent.employeeId").value(20))
                .andExpect(jsonPath("$[0].changedBy.employeeId").value(1));
    }

    private TicketResponse sampleTicketResponse(Long id, EmployeeSummaryResponse assignee) {
        LocalDateTime now = LocalDateTime.of(2026, 12, 12, 16, 0);
        return new TicketResponse(
                id,
                "VPN disconnects",
                "Drops every 10 minutes",
                new EmployeeSummaryResponse(10L, "Meera Kulkarni", "meera@workdesk.com", Role.EMPLOYEE),
                assignee,
                new CategoryResponse(3L, "NETWORK"),
                new PriorityResponse(3L, "HIGH"),
                new TicketStatusResponse(1L, "OPEN"),
                now,
                now
        );
    }
}
