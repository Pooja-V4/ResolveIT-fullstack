package com.workdesk.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.workdesk.config.SecurityConfig;
import com.workdesk.dto.request.CreateTicketRequest;
import com.workdesk.dto.request.TicketFilterCriteria;
import com.workdesk.dto.request.UpdateTicketRequest;
import com.workdesk.dto.request.UpdateTicketStatusRequest;
import com.workdesk.dto.response.CategoryResponse;
import com.workdesk.dto.response.EmployeeSummaryResponse;
import com.workdesk.dto.response.PagedResponse;
import com.workdesk.dto.response.PriorityResponse;
import com.workdesk.dto.response.TicketResponse;
import com.workdesk.dto.response.TicketStatusResponse;
import com.workdesk.enums.Role;
import com.workdesk.security.JwtAuthenticationFilter;
import com.workdesk.service.TicketService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        value = TicketController.class,
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = {SecurityConfig.class, JwtAuthenticationFilter.class}
        )
)
@AutoConfigureMockMvc(addFilters = false)
class TicketControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TicketService ticketService;

    @Test
    void createTicket_shouldReturnCreatedTicket() throws Exception {
        CreateTicketRequest request = new CreateTicketRequest(
                "VPN disconnects",
                "Drops every 10 minutes",
                3L,
                3L
        );

        TicketResponse response = sampleTicketResponse(101L, "OPEN");
        when(ticketService.createTicket(any(CreateTicketRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/v1/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ticketId").value(101))
                .andExpect(jsonPath("$.title").value("VPN disconnects"))
                .andExpect(jsonPath("$.status.statusName").value("OPEN"))
                .andExpect(jsonPath("$.createdBy.email").value("meera@workdesk.com"));
    }

    @Test
    void createTicket_shouldReturnBadRequestWhenValidationFails() throws Exception {
        CreateTicketRequest invalidRequest = new CreateTicketRequest("   ", "", null, -1L);

        mockMvc.perform(post("/api/v1/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest());

        verify(ticketService, never()).createTicket(any());
    }

    @Test
    void getTickets_shouldReturnPagedResponse() throws Exception {
        PagedResponse<TicketResponse> paged = new PagedResponse<>(
                List.of(sampleTicketResponse(101L, "OPEN")),
                0,
                10,
                1L,
                1,
                true
        );
        when(ticketService.getTickets(any(TicketFilterCriteria.class))).thenReturn(paged);

        mockMvc.perform(get("/api/v1/tickets")
                        .param("search", "vpn")
                        .param("status", "OPEN")
                        .param("priority", "HIGH")
                        .param("category", "NETWORK")
                        .param("employeeId", "10")
                        .param("assignedTo", "20")
                        .param("fromDate", "2026-12-01")
                        .param("toDate", "2026-12-12")
                        .param("sortBy", "priority")
                        .param("sortDirection", "ASC")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].ticketId").value(101))
                .andExpect(jsonPath("$.currentPage").value(0))
                .andExpect(jsonPath("$.pageSize").value(10))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.lastPage").value(true));

        ArgumentCaptor<TicketFilterCriteria> captor = ArgumentCaptor.forClass(TicketFilterCriteria.class);
        verify(ticketService).getTickets(captor.capture());
        TicketFilterCriteria captured = captor.getValue();
        assertThat(captured.search()).isEqualTo("vpn");
        assertThat(captured.status()).isEqualTo("OPEN");
        assertThat(captured.priority()).isEqualTo("HIGH");
        assertThat(captured.category()).isEqualTo("NETWORK");
        assertThat(captured.employeeId()).isEqualTo(10L);
        assertThat(captured.assignedTo()).isEqualTo(20L);
        assertThat(captured.fromDate()).isEqualTo("2026-12-01");
        assertThat(captured.toDate()).isEqualTo("2026-12-12");
        assertThat(captured.sortBy()).isEqualTo("priority");
        assertThat(captured.sortDirection()).isEqualTo("ASC");
    }

    @Test
    void getTicketById_shouldReturnTicket() throws Exception {
        when(ticketService.getTicketById(101L)).thenReturn(sampleTicketResponse(101L, "OPEN"));

        mockMvc.perform(get("/api/v1/tickets/101"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticketId").value(101))
                .andExpect(jsonPath("$.category.categoryName").value("NETWORK"))
                .andExpect(jsonPath("$.priority.priorityName").value("HIGH"));
    }

    @Test
    void updateTicket_shouldReturnUpdatedTicket() throws Exception {
        UpdateTicketRequest request = new UpdateTicketRequest("Updated VPN", "Updated details", 3L, 3L);
        when(ticketService.updateTicket(eq(101L), any(UpdateTicketRequest.class)))
                .thenReturn(sampleTicketResponse(101L, "OPEN"));

        mockMvc.perform(put("/api/v1/tickets/101")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticketId").value(101));
    }

    @Test
    void updateTicket_shouldReturnBadRequestWhenInvalid() throws Exception {
        UpdateTicketRequest invalid = new UpdateTicketRequest("", " ", 0L, null);

        mockMvc.perform(put("/api/v1/tickets/101")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());

        verify(ticketService, never()).updateTicket(any(), any());
    }

    @Test
    void deleteTicket_shouldReturnNoContent() throws Exception {
        mockMvc.perform(delete("/api/v1/tickets/101"))
                .andExpect(status().isNoContent());

        verify(ticketService).deleteTicket(101L);
    }

    @Test
    void updateTicketStatus_shouldReturnUpdatedTicket() throws Exception {
        UpdateTicketStatusRequest request = new UpdateTicketStatusRequest(2L, "Work has started");
        when(ticketService.updateTicketStatus(eq(101L), any(UpdateTicketStatusRequest.class)))
                .thenReturn(sampleTicketResponse(101L, "IN_PROGRESS"));

        mockMvc.perform(patch("/api/v1/tickets/101/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status.statusName").value("IN_PROGRESS"));
    }

    @Test
    void updateTicketStatus_shouldReturnBadRequestWhenStatusIdMissing() throws Exception {
        UpdateTicketStatusRequest invalid = new UpdateTicketStatusRequest(null, "Missing status");

        mockMvc.perform(patch("/api/v1/tickets/101/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());

        verify(ticketService, never()).updateTicketStatus(any(), any());
    }

    private TicketResponse sampleTicketResponse(Long id, String statusName) {
        LocalDateTime now = LocalDateTime.of(2026, 12, 12, 16, 0);
        return new TicketResponse(
                id,
                "VPN disconnects",
                "Drops every 10 minutes",
                new EmployeeSummaryResponse(10L, "Meera Kulkarni", "meera@workdesk.com", Role.EMPLOYEE),
                null,
                new CategoryResponse(3L, "NETWORK"),
                new PriorityResponse(3L, "HIGH"),
                new TicketStatusResponse(1L, statusName),
                now,
                now
        );
    }
}
