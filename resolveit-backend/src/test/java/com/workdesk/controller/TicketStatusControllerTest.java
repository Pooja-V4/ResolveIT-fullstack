package com.workdesk.controller;

import com.workdesk.config.SecurityConfig;
import com.workdesk.dto.response.TicketStatusResponse;
import com.workdesk.security.JwtAuthenticationFilter;
import com.workdesk.service.LookupService;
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
        value = TicketStatusController.class,
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = {SecurityConfig.class, JwtAuthenticationFilter.class}
        )
)
@AutoConfigureMockMvc(addFilters = false)
class TicketStatusControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LookupService lookupService;

    @Test
    void getAllTicketStatuses_shouldReturnLookupStatuses() throws Exception {
        when(lookupService.getAllTicketStatuses()).thenReturn(List.of(
                new TicketStatusResponse(1L, "OPEN"),
                new TicketStatusResponse(2L, "IN_PROGRESS"),
                new TicketStatusResponse(3L, "RESOLVED"),
                new TicketStatusResponse(4L, "CLOSED")
        ));

        mockMvc.perform(get("/api/v1/ticket-statuses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].statusName").value("OPEN"))
                .andExpect(jsonPath("$[1].statusName").value("IN_PROGRESS"))
                .andExpect(jsonPath("$[2].statusName").value("RESOLVED"))
                .andExpect(jsonPath("$[3].statusName").value("CLOSED"));
    }
}
