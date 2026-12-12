package com.workdesk.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.workdesk.dto.request.AssignTicketRequest;
import com.workdesk.dto.request.CreateTicketRequest;
import com.workdesk.dto.request.LoginRequest;
import com.workdesk.dto.request.UpdateTicketRequest;
import com.workdesk.dto.request.UpdateTicketStatusRequest;
import com.workdesk.entity.Employee;
import com.workdesk.entity.Priority;
import com.workdesk.entity.TicketCategory;
import com.workdesk.entity.TicketStatus;
import com.workdesk.enums.Role;
import com.workdesk.repository.EmployeeRepository;
import com.workdesk.repository.PriorityRepository;
import com.workdesk.repository.TicketCategoryRepository;
import com.workdesk.repository.TicketStatusRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Full-stack PostgreSQL integration test exercising authentication, ticket CRUD,
 * deletion protection, status workflow transitions, assignment/unassignment history,
 * Specification search/filtering/pagination, and dashboard aggregations.
 * Rolled back automatically after execution to keep {@code workdesk_db} clean.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@EnabledIfEnvironmentVariable(named = "DB_PASSWORD", matches = ".+")
@TestPropertySource(properties = {
        "app.jwt.secret=${JWT_SECRET:phase20-postgres-integration-test-secret-key-min-32-bytes}"
})
class WorkdeskPostgresIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private TicketCategoryRepository categoryRepository;

    @Autowired
    private PriorityRepository priorityRepository;

    @Autowired
    private TicketStatusRepository statusRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void fullTicketLifecycle_shouldPersistAndEnforcePoliciesInPostgres() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String password = "IntegrationPassword123!";
        String encoded = passwordEncoder.encode(password);

        Employee admin = saveEmployee("Test Admin", "it.admin." + suffix + "@workdesk.com", Role.ADMIN, encoded);
        Employee agent = saveEmployee("Test Agent", "it.agent." + suffix + "@workdesk.com", Role.SUPPORT_AGENT, encoded);
        Employee emp = saveEmployee("Test Employee", "it.emp." + suffix + "@workdesk.com", Role.EMPLOYEE, encoded);

        TicketCategory category = categoryRepository.findByCategoryNameIgnoreCase("NETWORK")
                .orElseGet(() -> categoryRepository.save(new TicketCategory("NETWORK")));
        Priority highPriority = priorityRepository.findByPriorityNameIgnoreCase("HIGH")
                .orElseGet(() -> priorityRepository.save(new Priority("HIGH")));
        TicketStatus openStatus = ensureStatus("OPEN");
        TicketStatus inProgressStatus = ensureStatus("IN_PROGRESS");
        TicketStatus closedStatus = ensureStatus("CLOSED");

        String adminToken = loginAndGetAccessToken(admin.getEmail(), password);
        String agentToken = loginAndGetAccessToken(agent.getEmail(), password);
        String empToken = loginAndGetAccessToken(emp.getEmail(), password);

        // 1. Employee creates ticket -> OPEN + initial history
        CreateTicketRequest createReq = new CreateTicketRequest(
                "Integration VPN outage " + suffix,
                "Corporate VPN drops repeatedly across floor 4 workstations.",
                category.getCategoryId(),
                highPriority.getPriorityId()
        );
        MvcResult createResult = mockMvc.perform(post("/api/v1/tickets")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + empToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status.statusName").value(openStatus.getStatusName()))
                .andExpect(jsonPath("$.createdBy.employeeId").value(emp.getEmployeeId()))
                .andReturn();

        long ticketId = objectMapper.readTree(createResult.getResponse().getContentAsString())
                .get("ticketId").asLong();

        // 2. Verify initial status history
        mockMvc.perform(get("/api/v1/tickets/" + ticketId + "/history")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + empToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].remarks").value("Ticket created"))
                .andExpect(jsonPath("$[0].newStatus.statusName").value("OPEN"));

        // 3. Employee updates own OPEN ticket
        mockMvc.perform(put("/api/v1/tickets/" + ticketId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + empToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateTicketRequest(
                                "Updated VPN outage " + suffix,
                                "Updated description: occurs on both Wi-Fi and wired LAN.",
                                category.getCategoryId(),
                                highPriority.getPriorityId()
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated VPN outage " + suffix));

        // 4. Deletion blocked by policy (403 for employee, 409 for admin due to history)
        mockMvc.perform(delete("/api/v1/tickets/" + ticketId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + empToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/tickets/" + ticketId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isConflict());

        // 5. Search, filter & paginate in PostgreSQL
        mockMvc.perform(get("/api/v1/tickets")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + empToken)
                        .param("search", suffix)
                        .param("status", "OPEN")
                        .param("priority", "HIGH")
                        .param("sortBy", "createdAt")
                        .param("sortDirection", "DESC")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].ticketId").value(ticketId));

        // 6. Admin assigns ticket to support agent -> assignment history recorded
        mockMvc.perform(patch("/api/v1/tickets/" + ticketId + "/assign")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new AssignTicketRequest(agent.getEmployeeId(), "Assigning to agent"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignedTo.employeeId").value(agent.getEmployeeId()));

        // 7. Invalid status transition rejected (400) and valid transition recorded (200)
        mockMvc.perform(patch("/api/v1/tickets/" + ticketId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + agentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateTicketStatusRequest(closedStatus.getStatusId(), "Invalid jump"))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/v1/tickets/" + ticketId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + agentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateTicketStatusRequest(inProgressStatus.getStatusId(), "Investigating VPN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status.statusName").value("IN_PROGRESS"));

        // 8. Admin unassigns ticket -> assignment history has 2 immutable entries
        mockMvc.perform(patch("/api/v1/tickets/" + ticketId + "/unassign")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignedTo").isEmpty());

        mockMvc.perform(get("/api/v1/tickets/" + ticketId + "/assignment-history")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].newAgent.employeeId").value(agent.getEmployeeId()))
                .andExpect(jsonPath("$[1].newAgent").isEmpty());

        // 9. Dashboard analytics queries execute cleanly against PostgreSQL
        MvcResult dashRes = mockMvc.perform(get("/api/v1/dashboard/summary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + empToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalTickets").value(1))
                .andExpect(jsonPath("$.inProgressTickets").value(1))
                .andReturn();

        JsonNode summary = objectMapper.readTree(dashRes.getResponse().getContentAsString());
        assertThat(summary.get("highPriorityTickets").asLong()).isEqualTo(1L);
    }

    private Employee saveEmployee(String name, String email, Role role, String encodedPassword) {
        Employee emp = new Employee(name, email, role, true);
        emp.setPasswordHash(encodedPassword);
        return employeeRepository.save(emp);
    }

    private TicketStatus ensureStatus(String statusName) {
        return statusRepository.findByStatusNameIgnoreCase(statusName)
                .orElseGet(() -> statusRepository.save(new TicketStatus(statusName)));
    }

    private String loginAndGetAccessToken(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(email, password))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("accessToken").asText();
    }
}
