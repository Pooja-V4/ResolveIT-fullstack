package com.workdesk.controller;

import com.workdesk.config.SecurityConfig;
import com.workdesk.dto.response.PriorityResponse;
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
        value = PriorityController.class,
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = {SecurityConfig.class, JwtAuthenticationFilter.class}
        )
)
@AutoConfigureMockMvc(addFilters = false)
class PriorityControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LookupService lookupService;

    @Test
    void getAllPriorities_shouldReturnLookupPriorities() throws Exception {
        when(lookupService.getAllPriorities()).thenReturn(List.of(
                new PriorityResponse(1L, "LOW"),
                new PriorityResponse(2L, "MEDIUM"),
                new PriorityResponse(3L, "HIGH")
        ));

        mockMvc.perform(get("/api/v1/priorities"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].priorityName").value("LOW"))
                .andExpect(jsonPath("$[1].priorityName").value("MEDIUM"))
                .andExpect(jsonPath("$[2].priorityName").value("HIGH"));
    }
}
