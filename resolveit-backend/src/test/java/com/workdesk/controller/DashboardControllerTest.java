package com.workdesk.controller;

import com.workdesk.config.SecurityConfig;
import com.workdesk.dto.response.CountMetricResponse;
import com.workdesk.dto.response.DashboardSummaryResponse;
import com.workdesk.security.JwtAuthenticationFilter;
import com.workdesk.service.DashboardService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        value = DashboardController.class,
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = {SecurityConfig.class, JwtAuthenticationFilter.class}
        )
)
@AutoConfigureMockMvc(addFilters = false)
class DashboardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DashboardService dashboardService;

    @Test
    void getSummary_shouldReturnSummaryMetrics() throws Exception {
        when(dashboardService.getSummary()).thenReturn(
                new DashboardSummaryResponse(25L, 8L, 6L, 7L, 4L, 5L, 3L)
        );

        mockMvc.perform(get("/api/v1/dashboard/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalTickets").value(25))
                .andExpect(jsonPath("$.openTickets").value(8))
                .andExpect(jsonPath("$.inProgressTickets").value(6))
                .andExpect(jsonPath("$.resolvedTickets").value(7))
                .andExpect(jsonPath("$.closedTickets").value(4))
                .andExpect(jsonPath("$.highPriorityTickets").value(5))
                .andExpect(jsonPath("$.assignedToMeTickets").value(3));
    }

    @Test
    void getBreakdownCounts_shouldReturnStatusPriorityAndCategoryCounts() throws Exception {
        when(dashboardService.getStatusCounts()).thenReturn(List.of(
                new CountMetricResponse("OPEN", 8L),
                new CountMetricResponse("IN_PROGRESS", 6L)
        ));
        when(dashboardService.getPriorityCounts()).thenReturn(List.of(
                new CountMetricResponse("HIGH", 5L)
        ));
        when(dashboardService.getCategoryCounts()).thenReturn(List.of(
                new CountMetricResponse("NETWORK", 10L)
        ));

        mockMvc.perform(get("/api/v1/dashboard/status-counts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].label").value("OPEN"))
                .andExpect(jsonPath("$[0].count").value(8));

        mockMvc.perform(get("/api/v1/dashboard/priority-counts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].label").value("HIGH"))
                .andExpect(jsonPath("$[0].count").value(5));

        mockMvc.perform(get("/api/v1/dashboard/category-counts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].label").value("NETWORK"))
                .andExpect(jsonPath("$[0].count").value(10));
    }
}
