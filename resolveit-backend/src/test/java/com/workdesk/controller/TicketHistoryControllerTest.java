package com.workdesk.controller;

import com.workdesk.config.SecurityConfig;
import com.workdesk.dto.response.EmployeeSummaryResponse;
import com.workdesk.dto.response.TicketStatusHistoryResponse;
import com.workdesk.dto.response.TicketStatusResponse;
import com.workdesk.enums.Role;
import com.workdesk.security.JwtAuthenticationFilter;
import com.workdesk.service.TicketHistoryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        value = TicketHistoryController.class,
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = {SecurityConfig.class, JwtAuthenticationFilter.class}
        )
)
@AutoConfigureMockMvc(addFilters = false)
class TicketHistoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TicketHistoryService ticketHistoryService;

    @Test
    void getTicketHistory_shouldReturnHistoryEntries() throws Exception {
        TicketStatusHistoryResponse initialEntry = new TicketStatusHistoryResponse(
                1L,
                101L,
                null,
                new TicketStatusResponse(1L, "OPEN"),
                new EmployeeSummaryResponse(10L, "Meera Kulkarni", "meera@workdesk.com", Role.EMPLOYEE),
                LocalDateTime.of(2026, 12, 12, 16, 0),
                "Ticket created"
        );
        when(ticketHistoryService.getTicketStatusHistory(101L)).thenReturn(List.of(initialEntry));

        mockMvc.perform(get("/api/v1/tickets/101/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].historyId").value(1))
                .andExpect(jsonPath("$[0].ticketId").value(101))
                .andExpect(jsonPath("$[0].newStatus.statusName").value("OPEN"))
                .andExpect(jsonPath("$[0].remarks").value("Ticket created"));
    }
}
