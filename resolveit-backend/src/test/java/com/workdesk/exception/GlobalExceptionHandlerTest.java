package com.workdesk.exception;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.workdesk.config.SecurityConfig;
import com.workdesk.controller.TicketController;
import com.workdesk.dto.request.CreateTicketRequest;
import com.workdesk.security.JwtAuthenticationFilter;
import com.workdesk.service.TicketService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TicketService ticketService;

    @Test
    void shouldMapResourceNotFoundTo404() throws Exception {
        when(ticketService.getTicketById(999L))
                .thenThrow(new ResourceNotFoundException("Ticket not found with id: 999"));

        mockMvc.perform(get("/api/v1/tickets/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Ticket not found with id: 999"))
                .andExpect(jsonPath("$.path").value("/api/v1/tickets/999"));
    }

    @Test
    void shouldMapConflictAndDuplicateTo409() throws Exception {
        when(ticketService.createTicket(any(CreateTicketRequest.class)))
                .thenThrow(new ResourceConflictException("Record is referenced by audit history"));

        CreateTicketRequest valid = new CreateTicketRequest("Title", "Desc", 1L, 1L);
        mockMvc.perform(post("/api/v1/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(valid)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"));

        when(ticketService.createTicket(any(CreateTicketRequest.class)))
                .thenThrow(new DataIntegrityViolationException("SELECT * FROM secret_sql"));

        mockMvc.perform(post("/api/v1/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(valid)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(
                        "Database constraint violation: duplicate value or referenced record prevents this operation"));
    }

    @Test
    void shouldMapValidationAndBusinessAndInvalidTransitionErrorsTo400() throws Exception {
        CreateTicketRequest invalid = new CreateTicketRequest("", "  ", null, -1L);
        mockMvc.perform(post("/api/v1/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.validationDetails.title").exists())
                .andExpect(jsonPath("$.validationDetails.description").exists())
                .andExpect(jsonPath("$.validationDetails.categoryId").exists())
                .andExpect(jsonPath("$.validationDetails.priorityId").exists());

        when(ticketService.updateTicketStatus(any(), any()))
                .thenThrow(new InvalidStatusTransitionException("Invalid status transition from 'OPEN' to 'CLOSED'"));
        mockMvc.perform(patch("/api/v1/tickets/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"statusId\":4,\"remarks\":\"skip\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Invalid status transition from 'OPEN' to 'CLOSED'"));

        mockMvc.perform(get("/api/v1/tickets/not-a-number"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Invalid value for parameter 'id'"));

        mockMvc.perform(get("/api/v1/tickets/0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed for request parameters"));

        mockMvc.perform(post("/api/v1/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed or unreadable JSON request body"));
    }

    @Test
    void shouldMapUnauthorizedAndForbiddenTo401And403() throws Exception {
        when(ticketService.getTicketById(1L))
                .thenThrow(new UnauthorizedException("Authentication required"));
        mockMvc.perform(get("/api/v1/tickets/1"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        when(ticketService.getTicketById(2L))
                .thenThrow(new ForbiddenException("Access denied"));
        mockMvc.perform(get("/api/v1/tickets/2"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void shouldSanitizeDatabaseAndUnexpected500Errors() throws Exception {
        when(ticketService.getTicketById(3L))
                .thenThrow(new QueryTimeoutException("JDBC URL jdbc:postgresql://secret-host/workdesk_db"));
        mockMvc.perform(get("/api/v1/tickets/3"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("A database error occurred while processing your request"));

        when(ticketService.getTicketById(4L))
                .thenThrow(new RuntimeException("NullPointerException at secret internal line"));
        mockMvc.perform(get("/api/v1/tickets/4"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("An unexpected internal error occurred"));
    }
}
